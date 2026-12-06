/* DACS Creation Wizard
 * Create = guided workspace. Existing pages remain list/detail screens for edit/delete.
 * The wizard mirrors the existing create form so existing C# bridge/save logic stays intact.
 */
(function () {
  'use strict';
  const CFG = {
    leads: { title:'Tạo Lead', eyebrow:'KHÁCH HÀNG TIỀM NĂNG', desc:'Khởi tạo Lead theo từng bước, sau đó tiếp tục chăm sóc ở danh sách Lead.', steps:['Thông tin Lead','Nguồn & phụ trách','Ghi chú & xác nhận'] },
    khachhang: { title:'Tạo khách hàng', eyebrow:'KHÁCH HÀNG', desc:'Tạo hồ sơ khách hàng mới theo luồng hướng dẫn.', steps:['Thông tin cơ bản','Liên hệ & địa chỉ','Kiểm tra & lưu'] },
    lichhen: { title:'Tạo lịch hẹn', eyebrow:'LỊCH HẸN', desc:'Đặt lịch hẹn theo từng bước để tránh thiếu thông tin.', steps:['Khách hàng','Thời gian','Địa điểm & nội dung'] },
    fna: { title:'Tạo phân tích nhu cầu', eyebrow:'FNA', desc:'Ghi nhận nhu cầu tài chính và tự động tính mức bảo vệ đề xuất.', steps:['Khách hàng','Thu nhập & chi tiêu','Tài sản & mục tiêu','Kết quả & lưu'] },
    sanpham: { title:'Tạo sản phẩm', eyebrow:'SẢN PHẨM', desc:'Khai báo sản phẩm theo từng nhóm thông tin.', steps:['Thông tin sản phẩm','Phí & quyền lợi','Kiểm tra & lưu'] },
    baogia: { title:'Tạo báo giá', eyebrow:'BÁO GIÁ', desc:'Tạo báo giá theo cùng kiểu wizard với hồ sơ yêu cầu.', steps:['Khách hàng','Sản phẩm & gói','Phí & thời hạn','Rà soát & lưu'] },
    hopdong: { title:'Tạo hợp đồng', eyebrow:'HỢP ĐỒNG', desc:'Khởi tạo hợp đồng từ báo giá hoặc nhập thông tin trực tiếp.', steps:['Nguồn & khách hàng','Sản phẩm & phí','Hiệu lực & phụ trách','Rà soát & lưu'] },
    dichvusaubanhang: { title:'Tạo yêu cầu dịch vụ', eyebrow:'DỊCH VỤ SAU BÁN HÀNG', desc:'Tiếp nhận yêu cầu dịch vụ theo luồng từng bước.', steps:['Khách hàng','Loại yêu cầu','Nội dung & xác nhận'] }
  };
  const page=(location.pathname.split('/').pop()||'index.html').replace('.html','') || 'index';
  const cfg=CFG[page]; if(!cfg) return;

  let wizard=null, originalForm=null, originalCard=null, originalParent=null, originalNextSibling=null, mode='create';
  const $=(s,r=document)=>r.querySelector(s);
  const $$=(s,r=document)=>[...r.querySelectorAll(s)];

  function controls(form){ return $$('input:not([type="hidden"]), select, textarea',form); }
  function sourceId(el){ return el.getAttribute('data-source-id') || el.id || ''; }
  function syncToSource(el){
    const id=sourceId(el), src=id && document.getElementById(id); if(!src) return;
    if(src.tagName==='SELECT') src.value=el.value; else if(src.type==='checkbox'||src.type==='radio') src.checked=el.checked; else src.value=el.value;
    // Form gốc thường có oninput/onchange riêng (VD: tự tính kết quả, nạp danh sách phụ
    // thuộc theo lựa chọn...). Vì ta chỉ set .value bằng JS nên các handler đó KHÔNG tự
    // chạy — bắn lại sự kiện input/change để mọi logic gắn trên form gốc vẫn hoạt động
    // đúng như khi người dùng gõ trực tiếp vào form gốc. Đây là mấu chốt để các bước của
    // wizard "liên kết" với nhau thay vì là các bản sao rời rạc không tính toán được gì.
    src.dispatchEvent(new Event('input',{bubbles:true}));
    src.dispatchEvent(new Event('change',{bubbles:true}));
  }
  function syncFromSource(){
    if(!originalForm||!wizard) return;
    $$('[data-source-id]',wizard).forEach(el=>{
      const src=document.getElementById(el.dataset.sourceId); if(!src) return;
      if(src.tagName==='SELECT') { el.innerHTML=src.innerHTML; el.value=src.value; el.disabled=src.disabled; }
      else if(src.type==='checkbox'||src.type==='radio') el.checked=src.checked;
      else if(src.tagName==='INPUT'||src.tagName==='TEXTAREA') el.value=src.value;
      // Các phần tử không phải ô nhập (VD: <span> hiển thị kết quả tự tính trong
      // .ket-qua-box) không có .value — phải đồng bộ bằng textContent, nếu không giá trị
      // đề xuất sẽ luôn hiện "0 ₫" dù các bước trước đã nhập đủ dữ liệu.
      else el.textContent=src.textContent;
    });
  }
  function mirrorEvents(){
    wizard.addEventListener('input',e=>{ if(wizard) showValidation(''); const c=e.target.closest('[data-source-id]'); if(c) syncToSource(c); },true);
    wizard.addEventListener('change',e=>{ const c=e.target.closest('[data-source-id]'); if(c) { syncToSource(c); setTimeout(syncFromSource,0); setTimeout(syncFromSource,350); } },true);
  }
  function fieldBlocks(form){
    const kids=[...form.children].filter(x=>!x.classList.contains('modal-actions') && x.type!=='hidden');
    const blocks=[];
    for(const el of kids){
      if(el.classList.contains('grid') || el.classList.contains('field') || el.classList.contains('section-label') || el.classList.contains('ket-qua-box')) blocks.push(el);
    }
    return blocks;
  }
  function makeStepBuckets(blocks,count){
    if(count<=1) return [blocks];
    // 1) Ánh xạ tường minh: mỗi khối trong form gốc khai báo data-step="N" (1-based) cho biết
    //    nó thuộc bước nào trong cfg.steps. Đây là nguồn chân lý duy nhất — không đoán mò theo
    //    vị trí DOM — nên tên bước và nội dung bước luôn khớp nhau, kể cả khi form gốc đổi cấu trúc.
    //    Bước cuối (thường là "Rà soát & lưu") được phép không có khối riêng: nó sẽ hiển thị
    //    bảng tóm tắt tự động (xem buildReviewSummary) thay vì một khối field giả.
    if(blocks.length){
      const explicit = blocks.every(b=>{
        const v=b.getAttribute('data-step'); if(v===null) return false;
        const n=Number(v); return Number.isInteger(n)&&n>=1&&n<=count;
      });
      if(explicit){
        const explicitBuckets=Array.from({length:count},()=>[]);
        blocks.forEach(b=>explicitBuckets[Number(b.getAttribute('data-step'))-1].push(b));
        const invalidGap = explicitBuckets.some((x,i)=>x.length===0 && i!==count-1);
        if(!invalidGap) return explicitBuckets;
      }
    }
    // 2) Dự phòng khi form chưa được gán data-step: dùng section-label làm ranh giới bước.
    const buckets=Array.from({length:count},()=>[]);
    const labels=blocks.filter(x=>x.classList.contains('section-label'));
    if(labels.length && labels.length>=count-1){
      let idx=0; let b=0;
      for(const x of blocks){ if(x.classList.contains('section-label') && b<count-1 && idx>0) b++; buckets[Math.min(b,count-1)].push(x); idx++; }
      if(buckets.every(x=>x.length)) return buckets;
    }
    // 3) Dự phòng cuối cùng: chia đều cơ học theo thứ tự DOM (không đảm bảo đúng ngữ nghĩa —
    //    nên gán data-step tường minh trên form gốc thay vì dựa vào nhánh này).
    for(const b of buckets) b.length=0;
    const n=blocks.length, base=Math.max(1,Math.ceil(n/count));
    for(let i=0;i<n;i++) buckets[Math.min(count-1,Math.floor(i/base))].push(blocks[i]);
    return buckets;
  }
  function fieldLabel(el){
    return (el.closest('.field')?.querySelector('label')?.textContent||el.closest('label')?.textContent||'').replace('*','').trim();
  }
  function fieldDisplayValue(el){
    if(el.tagName==='SELECT') return el.options[el.selectedIndex]?.text?.trim()||'';
    if(el.type==='checkbox'||el.type==='radio') return el.checked?'Có':'Không';
    return String(el.value||'').trim();
  }
  function escapeHtmlWizard(s){
    return String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  }
  function buildReviewSummary(pane){
    const holder=$('.cw-fields',pane); if(!holder) return;
    syncFromSource();
    const rows=[];
    $$('[data-source-id]',wizard).forEach(el=>{
      if(pane.contains(el)) return;
      const label=fieldLabel(el); if(!label) return;
      const val=fieldDisplayValue(el);
      rows.push(`<div class="cw-review-row"><span class="cw-review-label">${escapeHtmlWizard(label)}</span><span class="cw-review-value">${val?escapeHtmlWizard(val):'—'}</span></div>`);
    });
    holder.innerHTML=`<p class="cw-review-hint">Kiểm tra lại thông tin bên dưới trước khi lưu.</p>${rows.join('')}`;
  }
  function cloneBlock(block){
    const c=block.cloneNode(true);
    $$('[id]',c).forEach(el=>{ el.dataset.sourceId=el.id; el.removeAttribute('id'); });
    $$('[for]',c).forEach(el=>el.removeAttribute('for'));
    $$('[onclick]',c).forEach(el=>{ const x=el.getAttribute('onclick'); el.dataset.originalOnclick=x; });
    return c;
  }
  function build(){
    if(wizard) wizard.remove();
    const overlay=document.createElement('div'); overlay.className='creation-wizard-overlay'; overlay.id='creationWizard';
    overlay.innerHTML=`<div class="creation-wizard" role="dialog" aria-modal="true">
      <header class="cw-header"><div><div class="cw-eyebrow"></div><h2 class="cw-title"></h2><p class="cw-desc"></p></div><button type="button" class="cw-close" aria-label="Đóng">×</button></header>
      <div class="cw-stepper"></div>
      <div class="cw-validation" role="alert" aria-live="polite"></div>
      <div class="cw-body"><main class="cw-content"></main><aside class="cw-side"><div class="cw-progress-title">Mức độ hoàn thiện</div><div class="cw-progress"><span></span></div><strong class="cw-progress-text">0%</strong><div class="cw-checklist"></div></aside></div>
      <footer class="cw-footer"><button type="button" class="btn btn-outline cw-prev">← Quay lại</button><div><span class="cw-save">Đang nhập</span><button type="button" class="btn btn-primary cw-next">Tiếp tục →</button></div></footer>
    </div>`;
    document.body.appendChild(overlay); wizard=overlay;
    $('.cw-eyebrow',wizard).textContent=cfg.eyebrow; $('.cw-title',wizard).textContent=cfg.title; $('.cw-desc',wizard).textContent=cfg.desc;
    $('.cw-close',wizard).onclick=close;
    const blocks=fieldBlocks(originalForm); const buckets=makeStepBuckets(blocks,cfg.steps.length);
    const stepper=$('.cw-stepper',wizard), content=$('.cw-content',wizard); stepper.style.setProperty('--cw-count', String(cfg.steps.length));
    cfg.steps.forEach((name,i)=>{ const s=document.createElement('button'); s.type='button'; s.className='cw-step'; s.dataset.i=i; s.innerHTML=`<span>${i+1}</span><b>${name}</b>`; s.onclick=()=>go(i,true); stepper.appendChild(s); });
    buckets.forEach((bucket,i)=>{
      const pane=document.createElement('section'); pane.className='cw-pane'; pane.dataset.i=i; pane.hidden=i!==0;
      pane.innerHTML=`<div class="cw-pane-head"><div><span>BƯỚC ${i+1} / ${cfg.steps.length}</span><h3>${cfg.steps[i]}</h3></div></div><div class="cw-fields"></div>`;
      const holder=$('.cw-fields',pane);
      if(bucket.length){ bucket.forEach(b=>holder.appendChild(cloneBlock(b))); }
      else { pane.dataset.review='1'; }
      content.appendChild(pane);
    });
    mirrorEvents(); syncFromSource();
    $('.cw-next',wizard).onclick=next; $('.cw-prev',wizard).onclick=prev;
    go(0); updateChecklist();
  }
  function showPane(panes,i){
    panes.forEach((p,n)=>{ p.hidden=n!==i; });
    const shown=panes[i];
    // Luôn đồng bộ lại từ form gốc mỗi khi chuyển bước, kể cả bước không phải review:
    // bước "Kết quả & lưu" của FNA (và các bước tương tự ở module khác) chứa khối kết quả
    // tự tính (.ket-qua-box) được nhân bản từ form gốc — nếu không đồng bộ lại ở đây, các
    // ô kết quả sẽ đứng yên ở giá trị lúc mở wizard thay vì phản ánh dữ liệu vừa nhập.
    syncFromSource();
    if(shown && shown.dataset.review==='1') buildReviewSummary(shown);
  }
  function go(i, fromStepper=false){
    const panes=$$('.cw-pane',wizard), steps=$$('.cw-step',wizard); if(i<0||i>=panes.length) return;
    const current=Number(wizard.dataset.current||0);
    // Không cho nhảy cóc qua các bước chưa hoàn thành. Nếu bấm trực tiếp Bước 3/4...,
    // kiểm tra lần lượt các bước trước đó và dừng ngay tại bước còn thiếu.
    if(fromStepper && i>current){
      syncToSourceAll();
      for(let n=current;n<i;n++){
        if(!validatePane(n)){
          showPane(panes,n);
          steps.forEach((s,k)=>{s.classList.toggle('active',k===n);s.classList.toggle('complete',k<n);});
          wizard.dataset.current=n;
          $('.cw-prev',wizard).disabled=n===0;
          $('.cw-next',wizard).textContent=n===panes.length-1?'Lưu & tạo':'Tiếp tục →';
          updateChecklist();
          return;
        }
      }
    }
    showPane(panes,i); steps.forEach((s,n)=>s.classList.toggle('active',n===i));
    steps.forEach((s,n)=>s.classList.toggle('complete',n<i));
    wizard.dataset.current=i; $('.cw-prev',wizard).disabled=i===0; $('.cw-next',wizard).textContent=i===panes.length-1?'Lưu & tạo':'Tiếp tục →';
    updateChecklist();
  }
  function showValidation(msg){
    const el=$('.cw-validation',wizard);
    if(!el) return;
    el.textContent=msg||'';
    el.classList.toggle('show',!!msg);
  }
  function validatePane(index){
    const pane=$(`.cw-pane[data-i="${index}"]`,wizard);
    if(!pane) return true;
    showValidation('');
    for(const el of $$('input,select,textarea',pane)){
      const value=String(el.value||'').trim();
      if(el.required && !el.disabled && !value && el.type!=='checkbox' && el.type!=='radio'){
        const label=(el.closest('.field')?.querySelector('label')?.textContent||el.closest('label')?.textContent||el.getAttribute('name')||'thông tin bắt buộc').replace('*','').trim();
        showValidation(`Vui lòng điền: ${label}.`);
        el.focus(); return false;
      }
      if(el.required && !el.disabled && (el.type==='checkbox'||el.type==='radio') && !el.checked){
        showValidation('Vui lòng hoàn thành thông tin bắt buộc trước khi tiếp tục.');
        el.focus(); return false;
      }
      if(el.required && !el.disabled && value && typeof el.checkValidity==='function' && !el.checkValidity()){
        showValidation('Thông tin bạn nhập chưa đúng định dạng. Vui lòng kiểm tra lại.');
        el.focus(); return false;
      }
    }
    return true;
  }
  function validateCurrent(){
    syncToSourceAll();
    return validatePane(Number(wizard.dataset.current||0));
  }
  function syncToSourceAll(){ $$('[data-source-id]',wizard).forEach(syncToSource); }
  function next(){ const i=Number(wizard.dataset.current||0); if(!validateCurrent()) return; const total=$$('.cw-pane',wizard).length; if(i<total-1){ syncFromSource(); go(i+1); } else submitOriginal(); }
  function prev(){ const i=Number(wizard.dataset.current||0); if(i>0){syncFromSource();go(i-1);} }
  function submitOriginal(){
    syncToSourceAll();
    const f=originalForm; if(!f) return;
    // Không cho trình duyệt bật popup tiếng Anh; wizard đã kiểm tra bằng tiếng Việt.
    const required=$$('input,select,textarea',f).filter(el=>el.required && !el.disabled);
    const missing=required.find(el => (el.type==='checkbox'||el.type==='radio') ? !el.checked : !String(el.value||'').trim());
    if(missing){ showValidation('Vui lòng hoàn thành các trường bắt buộc trước khi lưu.'); return; }
    f.noValidate=true;
    if(typeof f.requestSubmit==='function') f.requestSubmit(); else f.dispatchEvent(new Event('submit',{bubbles:true,cancelable:true}));
    setTimeout(()=>{ const legacy=document.getElementById('modalForm'); if(legacy && !legacy.classList.contains('show')) close(); },800);
  }
  function updateChecklist(){
    if(!wizard) return; const total=cfg.steps.length, current=Number(wizard.dataset.current||0);
    // Tính theo bước ĐANG đứng (current+1), không phải số bước đã đi qua (current):
    // công thức cũ khiến bước cuối cùng không bao giờ đạt 100% (VD 4 bước thì bước cuối
    // chỉ hiện 75%) và mức tăng giữa các bước không đều với số bước hiển thị ở stepper.
    const done=Math.round(((current+1)/Math.max(1,total))*100); $('.cw-progress span',wizard).style.width=Math.max(8,done)+'%'; $('.cw-progress-text',wizard).textContent=done+'%';
    $('.cw-checklist',wizard).innerHTML=cfg.steps.map((s,i)=>`<div class="cw-check ${i<current?'done':i===current?'active':''}"><span>${i<current?'✓':i+1}</span>${s}</div>`).join('');
  }
  async function open(){
    mode='create'; originalCard=document.querySelector('#modalForm .modal-card'); originalForm=document.querySelector('#modalForm form');
    if(!originalCard||!originalForm) return;
    originalForm.noValidate = true;
    // Reuse each module's existing create initializer so it resets the form and loads
    // dynamic options. The legacy modal stays underneath, inaccessible to the user.
    try { if (typeof originalCreate === 'function') await originalCreate(); } catch (e) { console.warn('Create initializer:', e); }
    const legacyModal=document.getElementById('modalForm');
    if (legacyModal) legacyModal.classList.add('cw-legacy-hidden');
    build(); document.body.classList.add('cw-open');
  }
  function close(){
    if(wizard){ wizard.remove(); wizard=null; }
    const legacyModal=document.getElementById('modalForm');
    if(legacyModal) legacyModal.classList.remove('cw-legacy-hidden','show');
    document.body.classList.remove('cw-open');
  }
  window.__openCreationWizard=open;
  window.__closeCreationWizard=close;

  // Rewrite only CREATE entry points. Existing edit/delete handlers remain untouched.
  const originalCreate=window.moModalThem;
  window.moModalThem=function(){ open(); };
  // A few pages define async create functions; assignment above is still used by inline onclick.
  document.addEventListener('keydown',e=>{if(e.key==='Escape'&&wizard)close();});
})();
