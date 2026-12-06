"""Read-only MySQL and source-code console for the local seminar."""
from http.server import ThreadingHTTPServer, BaseHTTPRequestHandler
from pathlib import Path
from urllib.parse import urlparse, parse_qs
import argparse, datetime, json, shutil, subprocess

ROOT = Path(__file__).resolve().parent.parent
parser = argparse.ArgumentParser()
parser.add_argument('--port', type=int, default=5109)
parser.add_argument('--compose-project', default='nhom09-seminar')
parser.add_argument('--database', choices=['nhom09_enrollment','nhom09_wizard_test','nhom09_upgrade_demo'], default='nhom09_upgrade_demo')
args = parser.parse_args()
DOCKER = shutil.which('docker') or '/usr/local/bin/docker'
JAVA = ROOT/'src/main/java/com/hosobaohiem/web/enrollment'
SOURCES = {n: JAVA/n for n in ['EnrollmentController.java','InsuranceCart.java','PricingService.java','OrderService.java','InsuranceOrder.java','InsuranceOrderDetail.java']}
SOURCES['enrollment-schema.sql'] = ROOT/'src/main/resources/enrollment-schema.sql'
SOURCES['EnrollmentIntegrationTest.java'] = ROOT/'src/test/java/com/hosobaohiem/web/enrollment/EnrollmentIntegrationTest.java'
SOURCES['thamgia.js'] = ROOT/'src/main/resources/static/thamgia.js'
COUNT_SQL = "SELECT 'orders',COUNT(*) FROM nb_order UNION ALL SELECT 'details',COUNT(*) FROM nb_order_detail UNION ALL SELECT 'beneficiaries',COUNT(*) FROM nb_beneficiary UNION ALL SELECT 'audits',COUNT(*) FROM nb_order_audit;"

def query(sql):
    result = subprocess.run([DOCKER,'compose','-p',args.compose_project,'exec','-T','mysql','sh','-c',
        'MYSQL_PWD="$MYSQL_PASSWORD" mysql --default-character-set=utf8mb4 --batch --raw --skip-column-names -unhom09 "$2" -e "$1"','sh',sql,args.database],
        cwd=ROOT,text=True,encoding='utf-8',capture_output=True,check=True,timeout=15)
    return [line.split('\t') for line in result.stdout.strip().splitlines() if line]

class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.headers.get('Host') not in (f'localhost:{args.port}',f'127.0.0.1:{args.port}') or (self.headers.get('Sec-Fetch-Site') == 'cross-site' and self.headers.get('Sec-Fetch-Mode') != 'navigate'):
            self.send_error(403); return
        route = urlparse(self.path)
        try:
            if route.path == '/':
                document = (ROOT/'docs/demo-console.html').read_text(encoding='utf-8').replace('nhom09_enrollment', args.database)
                if args.database in ('nhom09_wizard_test','nhom09_upgrade_demo'): document=document.replace('localhost:5088','localhost:5108')
                body = document.encode(); mime = 'text/html; charset=utf-8'
            elif route.path == '/data':
                counts = {k:int(v) for k,v in query(COUNT_SQL)}
                data = {'database':args.database,'counts':counts,'updatedAt':datetime.datetime.now().isoformat(timespec='seconds'),
                    'orders':query('SELECT id,application_number,status,payment_status,installment_premium FROM nb_order ORDER BY id DESC LIMIT 5;'),
                    'details':query('SELECT id,order_id,product_code,quantity,sum_assured,installment_premium,tariff_version FROM nb_order_detail WHERE order_id=(SELECT MAX(id) FROM nb_order) ORDER BY id;'),
                    'beneficiaries':query('SELECT id,order_id,full_name,relationship,percentage FROM nb_beneficiary WHERE order_id=(SELECT MAX(id) FROM nb_order) ORDER BY id;'),
                    'audits':query('SELECT id,order_id,actor,event,occurred_at FROM nb_order_audit WHERE order_id=(SELECT MAX(id) FROM nb_order) ORDER BY id;')}
                body = json.dumps(data,ensure_ascii=False).encode(); mime = 'application/json; charset=utf-8'
            elif route.path == '/schema':
                body = json.dumps({'columns':query("SELECT TABLE_NAME,COLUMN_NAME,COLUMN_TYPE,IS_NULLABLE,COLUMN_KEY FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME LIKE 'nb_%' ORDER BY TABLE_NAME,ORDINAL_POSITION;"),
                    'relations':query("SELECT TABLE_NAME,COLUMN_NAME,REFERENCED_TABLE_NAME,REFERENCED_COLUMN_NAME FROM information_schema.KEY_COLUMN_USAGE WHERE TABLE_SCHEMA=DATABASE() AND REFERENCED_TABLE_NAME IS NOT NULL ORDER BY TABLE_NAME;")}).encode(); mime='application/json'
            elif route.path == '/sources':
                body=json.dumps(list(SOURCES)).encode(); mime='application/json'
            elif route.path == '/source':
                name=parse_qs(route.query).get('file',[''])[0]
                if name not in SOURCES: self.send_error(404); return
                body=json.dumps({'file':name,'path':str(SOURCES[name].relative_to(ROOT)),'content':SOURCES[name].read_text(encoding='utf-8')},ensure_ascii=False).encode();mime='application/json; charset=utf-8'
            else: self.send_error(404); return
            self.send_response(200);self.send_header('Content-Type',mime);self.send_header('Content-Length',str(len(body)))
            self.send_header('Cache-Control','no-store');self.send_header('X-Content-Type-Options','nosniff');self.end_headers();self.wfile.write(body)
        except Exception as error:
            print(type(error).__name__,flush=True);self.send_error(503,'MySQL unavailable')

print(f'Seminar console: http://localhost:{args.port}',flush=True)
ThreadingHTTPServer(('127.0.0.1',args.port),Handler).serve_forever()
