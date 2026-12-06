// One synthetic transaction scenario, isolated in nhom09_upgrade_demo.
const { chromium } = require(process.env.PLAYWRIGHT_MODULE || "playwright");
const fs = require("node:fs"),
  path = require("node:path"),
  assert = require("node:assert/strict"),
  crypto = require("node:crypto");
(async () => {
  const browser = await chromium.launch({
    headless: true,
    executablePath:
      "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
  });
  try {
    const context = await browser.newContext({
      viewport: { width: 1600, height: 1100 },
    });
    const app = await context.newPage(),
      db = await context.newPage(),
      errors = [];
    db.on("pageerror", (e) => errors.push(e.message));
    app.on("pageerror", (e) => errors.push(e.message));
    await app.goto("http://127.0.0.1:5108/dangnhap.html");
    await app.locator("#tenDangNhap").fill("admin");
    await app.locator("#matKhau").fill("admin123");
    await app.locator("#btnDangNhap").click();
    await app.waitForURL("**/index.html");
    await app.goto("http://127.0.0.1:5108/thamgia.html");
    await app.waitForFunction(
      () =>
        document.querySelector("main").getAttribute("aria-busy") === "false",
    );
    async function api(route, method = "GET", body) {
      return app.evaluate(
        async ({ route, method, body }) => {
          const b = await (await fetch("/api/enrollment/bootstrap")).json();
          const r = await fetch("/api/enrollment" + route, {
            method,
            headers: {
              "Content-Type": "application/json",
              "X-CSRF-Token": b.csrfToken,
            },
            body: body === undefined ? undefined : JSON.stringify(body),
          });
          return {
            status: r.status,
            body: r.status === 204 ? null : await r.json(),
          };
        },
        { route, method, body },
      );
    }
    assert.equal(
      (
        await api("/cart", "PUT", {
          productCode: "DEMO-LIFE",
          sumAssured: 500000000,
          quantity: 1,
        })
      ).status,
      200,
    );
    assert.equal(
      (
        await api("/cart", "PUT", {
          productCode: "DEMO-ACCIDENT",
          sumAssured: 100000000,
          quantity: 1,
        })
      ).status,
      200,
    );
    const today = new Date(),
      dob = `${today.getFullYear() - 30}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;
    const application = {
      fullName: "Nguyễn Minh An (mẫu DB)",
      dateOfBirth: dob,
      phone: "0900000001",
      occupation: "Nhân viên văn phòng (mẫu)",
      annualIncome: 240000000,
      coverageYears: 20,
      paymentYears: 20,
      frequency: "ANNUAL",
      selfInsured: true,
      healthAnswer: "NO",
      healthDetails: "",
      beneficiaries: [
        {
          fullName: "Trần Hoài Bình (mẫu)",
          dateOfBirth: "1997-02-10",
          relationship: "Vợ/chồng (mẫu)",
          percentage: 100,
        },
      ],
      truthfulDeclaration: true,
      termsAcknowledged: true,
      dataConsent: true,
    };
    const q = await api("/quote", "POST", application);
    assert.equal(q.status, 200);
    assert.equal(q.body.installmentPremium, 6200000);
    await db.goto("http://127.0.0.1:5109");
    await db.locator("#counts tr").first().waitFor();
    async function getDB() {
      const r = await context.request.get("http://127.0.0.1:5109/data");
      assert.equal(r.status(), 200);
      const d = await r.json();
      assert.equal(d.database, "nhom09_upgrade_demo");
      return d;
    }
    async function mark(id) {
      await Promise.all([
        db.waitForResponse(
          (r) => r.url().endsWith("/data") && r.status() === 200,
        ),
        db.locator(id).click(),
      ]);
      await db.waitForFunction(
        () => !document.querySelector("#refresh").disabled,
      );
    }
    const dir = path.resolve("docs/minh-chung-v3");
    fs.mkdirSync(dir, { recursive: true });
    await mark("#baseline");
    const before = await getDB();
    await db
      .locator("#tab-data .card")
      .first()
      .screenshot({ path: path.join(dir, "10-mysql-truoc.png") });
    const failed = await api("/submit", "POST", {
      quoteId: q.body.id,
      failurePoint: "AFTER_FIRST_DETAIL",
    });
    assert.equal(failed.status, 409);
    assert.equal(failed.body.code, "DEMO_ROLLBACK");
    await mark("#mark-rollback");
    const rollback = await getDB();
    assert.deepEqual(rollback.counts, before.counts);
    await db
      .locator("#tab-data .card")
      .first()
      .screenshot({ path: path.join(dir, "11-mysql-sau-rollback.png") });
    const success = await api("/submit", "POST", {
      quoteId: q.body.id,
      failurePoint: "NONE",
    });
    assert.equal(success.status, 200);
    await mark("#mark-commit");
    const committed = await getDB();
    const delta = {};
    for (const [key, n] of Object.entries({
      orders: 1,
      details: 2,
      beneficiaries: 1,
      audits: 1,
    })) {
      delta[key] = committed.counts[key] - before.counts[key];
      assert.equal(delta[key], n);
    }
    const latest = committed.orders[0];
    assert.equal(latest[1], success.body.applicationNumber);
    assert.equal(committed.details.length, 2);
    assert.ok(committed.details.every((d) => d[1] === latest[0]));
    await db
      .locator("#tab-data .card")
      .first()
      .screenshot({ path: path.join(dir, "12-mysql-ba-moc.png") });
    await db
      .locator("#records .card")
      .nth(1)
      .screenshot({ path: path.join(dir, "13-mysql-order-detail.png") });
    await db
      .locator("#counts")
      .locator("xpath=..")
      .screenshot({ path: path.join(dir, "15-mysql-table-three-phases.png") });
    await db.addStyleTag({content:'#records table{font-size:20px}#records th{font-size:16px}'});
    await db
      .locator("#records .card")
      .nth(1)
      .locator("table")
      .screenshot({ path: path.join(dir, "16-mysql-order-detail-table.png") });
    const orderTable = db.locator('#records .card').first().locator('table');
    const box = await orderTable.boundingBox(), row = await orderTable.locator('tbody tr').first().boundingBox();
    await db.screenshot({path:path.join(dir,'17-mysql-order-table.png'),clip:{x:box.x,y:box.y,width:box.width,height:row.y+row.height-box.y}});
    await app.locator("#nav-history").click();
    await app.locator("#history-panel").waitFor({ state: "visible" });
    await app.locator("#history [data-detail]").first().click();
    await app.locator("#result").waitFor({ state: "visible" });
    assert.ok(
      (await app.locator("#result").innerText()).includes(
        success.body.applicationNumber,
      ),
    );
    await app
      .locator("#result")
      .screenshot({ path: path.join(dir, "14-yeu-cau-cung-run.png") });
    const proof = {
      runId: crypto.randomUUID(),
      database: "nhom09_upgrade_demo",
      quoteId: q.body.id,
      applicationNumber: success.body.applicationNumber,
      before,
      rollback,
      committed,
      delta,
      errors,
    };
    fs.writeFileSync(
      path.join(dir, "mysql-three-phases.json"),
      JSON.stringify(proof, null, 2),
    );
    assert.deepEqual(errors, []);
    console.log(
      JSON.stringify(
        {
          runId: proof.runId,
          before: before.counts,
          rollback: rollback.counts,
          commit: committed.counts,
          delta,
          applicationNumber: proof.applicationNumber,
          errors,
        },
        null,
        2,
      ),
    );
  } finally {
    await browser.close();
  }
})().catch((e) => {
  console.error(e);
  process.exitCode = 1;
});
