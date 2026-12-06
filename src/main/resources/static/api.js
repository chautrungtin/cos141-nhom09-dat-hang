(function(){
  const base='/api/';
  window.HSYCApiBase=base;
  window.goiBridge=async function(name,...args){
    const r=await fetch(base+'bridge/'+encodeURIComponent(name),{method:'POST',headers:{'Content-Type':'application/json'},credentials:'same-origin',body:JSON.stringify(args)});
    const t=await r.text(); if(!r.ok){let m='Không thể kết nối với máy chủ.';try{const o=JSON.parse(t);m=o.message||o.Message||m}catch(_){if(t)m=t}throw new Error(m)} try{return JSON.parse(t)}catch(_){return t};
  };
  window.webUpload=async function(url,file){const fd=new FormData();fd.append('file',file);const r=await fetch(url.startsWith('/api/')?url:base+url,{method:'POST',body:fd,credentials:'same-origin'});const t=await r.text();let x={};try{x=JSON.parse(t)}catch(_){}if(!r.ok)throw new Error(x.message||'Không thể tải tệp lên máy chủ.');return x;};
  window.webOpenFile=function(path){window.open(base+'files/open?path='+encodeURIComponent(path),'_blank','noopener');};
  window.webDownloadCsv=function(title,columns,rows){function cell(v){const s=String(v==null?'':v).replace(/"/g,'""');return /[",\n]/.test(s)?'"'+s+'"':s}const csv='\uFEFF'+[columns].concat(rows||[]).map(r=>r.map(cell).join(',')).join('\r\n');const a=document.createElement('a');a.href=URL.createObjectURL(new Blob([csv],{type:'text/csv;charset=utf-8'}));a.download=(title||'BaoCao')+'_'+new Date().toISOString().slice(0,16).replace(/[-:T]/g,'')+'.csv';a.click();setTimeout(()=>URL.revokeObjectURL(a.href),1000);};
  // CHI CHO NHAP SO: gan cho moi input co data-only-so="dienthoai|cccd|tien|tyle".
  // Dung chung 1 noi (api.js duoc load o moi trang) de khong phai sua JS rieng le tung trang.
  // Loc tren su kien 'input' (bat ca go tay, dan, keo-tha) - khong dung keypress vi khong chan duoc paste.
  var QUY_TAC_ONLY_SO = {
    dienthoai: { maxlength: 11 },
    cccd:      { maxlength: 12 },
    tien:      { maxlength: 15 },
    tyle:      { maxlength: 3, max: 100 }
  };
  function ganChiChoNhapSo(el){
    var kieu = el.getAttribute('data-only-so');
    var qt = QUY_TAC_ONLY_SO[kieu];
    if (!qt || el.dataset.onlySoDaGan === '1') return;
    el.dataset.onlySoDaGan = '1';
    if (!el.hasAttribute('inputmode')) el.setAttribute('inputmode', kieu === 'dienthoai' ? 'tel' : 'numeric');
    el.addEventListener('input', function(){
      var v = el.value.replace(/[^0-9]/g, '');
      if (qt.maxlength) v = v.slice(0, qt.maxlength);
      if (qt.max !== undefined && v !== '' && Number(v) > qt.max) v = String(qt.max);
      if (v !== el.value) el.value = v;
    });
  }
  function khoiTaoChiChoNhapSo(){
    var els = document.querySelectorAll('[data-only-so]');
    for (var i = 0; i < els.length; i++) ganChiChoNhapSo(els[i]);
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', khoiTaoChiChoNhapSo);
  else khoiTaoChiChoNhapSo();
  window.HSYCGanChiChoNhapSo = khoiTaoChiChoNhapSo;
})();
