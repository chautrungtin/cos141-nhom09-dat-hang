"use strict";
const $ = (id) => document.getElementById(id);
const form = $("application-form");
const scrollBehavior = () =>
  matchMedia("(prefers-reduced-motion: reduce)").matches ? "auto" : "smooth";
const esc = (s) =>
  String(s ?? "").replace(
    /[&<>"']/g,
    (c) =>
      ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[
        c
      ],
  );
const money = (n) =>
  new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(
    n,
  );
const periods = {
  ANNUAL: "năm",
  HALF_YEARLY: "nửa năm",
  QUARTERLY: "quý",
  MONTHLY: "tháng",
};
const stepNames = [
  "Người tham gia",
  "Phương án bảo vệ",
  "Sức khỏe, thụ hưởng",
  "Kiểm tra tờ khai",
  "Xác nhận và gửi",
];
let csrf = "",
  products = [],
  items = [],
  currentQuote = null,
  demoEnabled = false;
let step = 1,
  visited = 1,
  busy = true,
  draftTimer,
  draftQueue = Promise.resolve(),
  lastSaved = "",
  pendingRemove = null,
  initialized = false;
const bootControls = [
  ...document.querySelectorAll(
    "main button, main input, main select, main textarea",
  ),
].map((el) => [el, el.disabled]);
bootControls.forEach(([el]) => (el.disabled = true));
document.querySelector("main").setAttribute("aria-busy", "true");

async function api(path, method = "GET", body) {
  const response = await fetch("/api/enrollment" + path, {
    method,
    credentials: "same-origin",
    cache: "no-store",
    headers: { "Content-Type": "application/json", "X-CSRF-Token": csrf },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (response.status === 204) return null;
  let data;
  try {
    data = await response.json();
  } catch (_) {
    throw new Error("Chưa đọc được phản hồi máy chủ. Hãy thử lại.");
  }
  if (!response.ok) {
    if (response.status === 401) location.href = "dangnhap.html";
    const error = new Error(data.message || "Không thể xử lý yêu cầu.");
    error.code = data.code;
    throw error;
  }
  return data;
}
function message(text, error = false) {
  $("message").textContent = text;
  $("message").className = error ? "error" : "";
  $("message").hidden = false;
  if (error) {
    $("message").scrollIntoView({
      block: "center",
      behavior: scrollBehavior(),
    });
    $("message").focus({ preventScroll: true });
  }
}
function clearMessage() {
  $("message").hidden = true;
}
function numberValue(input) {
  return input.value.trim() === "" ? null : Number(input.value);
}
function application() {
  const f = form.elements;
  return {
    fullName: f.fullName.value,
    dateOfBirth: f.dateOfBirth.value || null,
    phone: f.phone.value,
    occupation: f.occupation.value,
    annualIncome: numberValue(f.annualIncome),
    coverageYears: numberValue(f.coverageYears),
    paymentYears: numberValue(f.coverageYears),
    frequency: f.frequency.value,
    selfInsured: f.selfInsured.checked,
    healthAnswer: f.healthAnswer.value,
    healthDetails: f.healthAnswer.value === "YES" ? f.healthDetails.value : "",
    beneficiaries: [...$("beneficiaries").children].map((el) =>
      Object.fromEntries(
        [...el.querySelectorAll("[data-field]")].map((input) => [
          input.dataset.field,
          input.dataset.field === "percentage"
            ? numberValue(input)
            : input.value || (input.type === "date" ? null : ""),
        ]),
      ),
    ),
    truthfulDeclaration: f.truthfulDeclaration.checked,
    termsAcknowledged: f.termsAcknowledged.checked,
    dataConsent: f.dataConsent.checked,
  };
}
function restore(a) {
  if (!a) return;
  for (const [key, value] of Object.entries(a)) {
    const input = form.elements[key];
    if (!input) continue;
    if (input.type === "checkbox") input.checked = value === true;
    else input.value = value ?? "";
  }
  $("beneficiaries").innerHTML = "";
  (a.beneficiaries || []).forEach(beneficiary);
  if (!$("beneficiaries").children.length) beneficiary();
  healthVisibility();
  updateBeneficiaries();
  updateSummary();
}
function invalidate() {
  currentQuote = null;
  $("evidence").innerHTML = "";
  visited = Math.min(visited, step);
  renderSteps();
  updateSummary();
}
function scheduleDraft(resetConfirmations = true) {
  if (!initialized) return;
  if (resetConfirmations)
    for (const key of ["truthfulDeclaration", "termsAcknowledged"])
      form.elements[key].checked = false;
  invalidate();
  $("draft-state").textContent = "Có thay đổi chưa lưu";
  clearTimeout(draftTimer);
  draftTimer = setTimeout(
    () =>
      flushDraft().catch(() => {
        $("draft-state").textContent = "Chưa lưu được, hãy thử lại";
      }),
    650,
  );
}
async function flushDraft() {
  clearTimeout(draftTimer);
  const a = application(),
    serialized = JSON.stringify(a);
  draftQueue = draftQueue
    .catch(() => {})
    .then(async () => {
      if (!a.dataConsent) {
        if (lastSaved) await api("/draft", "DELETE");
        lastSaved = "";
        $("draft-state").textContent =
          "Chưa lưu nháp · Cần đồng ý xử lý dữ liệu";
        return;
      }
      if (serialized === lastSaved) return;
      $("draft-state").textContent = "Đang lưu nháp…";
      await api("/draft", "PUT", a);
      lastSaved = serialized;
      $("draft-state").textContent = "Đã lưu nháp trong phiên";
    });
  return draftQueue;
}
function renderSteps() {
  $("journey-progress").value = step - 1;
  $("journey-position").textContent = `Bước ${step} trong 5 bước`;
  $("journey-next").textContent =
    step < 5 ? `Tiếp theo: ${stepNames[step]}` : "Kiểm tra phí trước khi gửi";
  $("steps").innerHTML = stepNames
    .map(
      (name, i) =>
        `<li class="${i + 1 < step ? "completed" : ""}"><button type="button" data-goto="${i + 1}" ${i + 1 === step ? 'aria-current="step"' : ""} ${i + 1 > visited || busy ? "disabled" : ""}><span class="step-number">${String(i + 1).padStart(2, "0")}</span><span>${name}</span></button></li>`,
    )
    .join("");
}
function goTo(n, focus = true) {
  if (n === 5 && !currentQuote) n = 4;
  step = n;
  visited = Math.max(visited, n);
  sessionStorage.setItem("enrollment.step", String(n));
  document
    .querySelectorAll(".step-panel")
    .forEach((el) => (el.hidden = Number(el.dataset.step) !== n));
  $("back-button").hidden = n === 1;
  $("next-button").hidden = n === 5;
  $("submit-application").hidden = n !== 5;
  $("next-button").textContent = n === 4 ? "Tính phí và tiếp tục" : "Tiếp tục";
  $("step-hint").textContent = `Bước ${n} / 5`;
  if (n === 4) renderReview();
  renderSteps();
  updateSummary();
  tickQuote();
  if (focus) {
    $("heading-" + n).focus({ preventScroll: true });
    $("application-workspace").scrollIntoView({
      block: "start",
      behavior: scrollBehavior(),
    });
  }
}
async function withBusy(action) {
  if (busy) return;
  busy = true;
  document.querySelector("main").setAttribute("aria-busy", "true");
  const controls = [
    ...document.querySelectorAll(
      "main button, main input, main select, main textarea",
    ),
  ].map((el) => [el, el.disabled]);
  controls.forEach(([el]) => (el.disabled = true));
  renderSteps();
  try {
    await action();
  } catch (e) {
    message(e.message, true);
  } finally {
    busy = false;
    document.querySelector("main").setAttribute("aria-busy", "false");
    controls.forEach(([el, disabled]) => {
      if (el.isConnected) el.disabled = disabled;
    });
    renderSteps();
    updateSummary();
    tickQuote();
  }
}
function validVisibleFields() {
  const panel = document.querySelector(`.step-panel[data-step="${step}"]`);
  for (const input of panel.querySelectorAll("input,select,textarea")) {
    if (input.closest("[hidden]") || input.closest("#catalog")) continue;
    const disabled = input.disabled;
    input.disabled = false;
    const valid = input.checkValidity();
    if (!valid) {
      input.reportValidity();
      input.disabled = disabled;
      return false;
    }
    input.disabled = disabled;
  }
  return true;
}
async function next() {
  clearMessage();
  if (
    step === 2 &&
    items.some(
      (s) =>
        Number($("sum-" + s.productCode).value) * 1000000 !==
        Number(s.sumAssured),
    )
  )
    throw new Error(
      "Có mức bảo vệ chưa được áp dụng. Bấm “Cập nhật mức bảo vệ” ở quyền lợi đã sửa trước khi tiếp tục.",
    );
  if (!validVisibleFields()) return;
  await flushDraft();
  await api(
    "/validate/" + ["profile", "plan", "declaration", "review"][step - 1],
    "POST",
    application(),
  );
  if (step === 4) {
    const q = await api("/quote", "POST", application());
    showQuote(q);
    goTo(5);
  } else goTo(step + 1);
}
function healthVisibility() {
  const yes = form.elements.healthAnswer.value === "YES";
  $("health-details-field").hidden = !yes;
  form.elements.healthDetails.required = yes;
}
function beneficiary(data = {}) {
  if ($("beneficiaries").children.length >= 5) return;
  const el = document.createElement("div");
  el.className = "beneficiary";
  el.innerHTML = `<div class="beneficiary-title"><h4>Người thụ hưởng</h4><button type="button" class="text-button" data-remove-beneficiary>Bỏ người này</button></div><div class="fields"><label>Họ và tên<input data-field="fullName" required maxlength="160" value="${esc(data.fullName || "")}"></label><label>Ngày sinh<input data-field="dateOfBirth" type="date" required value="${esc(data.dateOfBirth || "")}"></label><label>Quan hệ với người được bảo hiểm<input data-field="relationship" required maxlength="80" value="${esc(data.relationship || "")}"></label><label>Tỷ lệ thụ hưởng (%)<input data-field="percentage" type="number" required min="0.01" max="100" step="0.01" value="${esc(data.percentage ?? 100)}"></label></div>`;
  $("beneficiaries").append(el);
  updateBeneficiaries();
}
function updateBeneficiaries() {
  let units = 0;
  [...$("beneficiaries").children].forEach((el, i) => {
    el.querySelector("h4").textContent = `Người thụ hưởng ${i + 1}`;
    units += Math.round(
      (Number(el.querySelector('[data-field="percentage"]').value) || 0) * 100,
    );
  });
  $("beneficiary-total").textContent =
    `Tổng ${new Intl.NumberFormat("vi-VN", { maximumFractionDigits: 2 }).format(units / 100)} / 100%`;
  $("beneficiary-total").classList.toggle("invalid", units !== 10000);
  $("add-beneficiary").disabled =
    busy || $("beneficiaries").children.length >= 5;
}
function renderCatalog() {
  const ordered = [...products].sort(
    (a, b) => (a.kind === "MAIN" ? 0 : 1) - (b.kind === "MAIN" ? 0 : 1),
  );
  $("catalog").innerHTML = ordered
    .map((p) => {
      const selected = items.find((s) => s.productCode === p.code),
        main = items.find((s) => s.productCode === p.requiredMainCode),
        rider = p.kind === "RIDER";
      return `<article class="product ${selected ? "selected" : ""}"><div class="product-visual" aria-hidden="true"><svg viewBox="0 0 32 32"><path d="M16 3 27 7v9c0 6-5 10-11 13C10 26 5 22 5 16V7Z"/><path d="${rider ? "M16 10v12M10 16h12" : "m10 16 4 4 8-9"}"/></svg></div><span class="product-tag">${rider ? "QUYỀN LỢI BỔ TRỢ" : "SẢN PHẨM CHÍNH"}</span>${selected ? '<span class="selected-label">Đã chọn</span>' : ""}<h3>${esc(p.name)}</h3><p class="product-description">${rider ? "Bổ sung mức bảo vệ trước rủi ro tai nạn cho cùng người được bảo hiểm." : "Mức bảo vệ sinh mạng theo sản phẩm giả định của bài tập."}</p><div class="product-facts"><span>Tuổi tham gia <strong>${p.minAge}–${p.maxAge}</strong></span><span>Tuổi kết thúc tối đa <strong>${p.maxMaturityAge}</strong></span><span>${esc(p.tariffVersion)}</span></div><div class="product-config"><label>Số tiền bảo hiểm (triệu đồng)<input id="sum-${esc(p.code)}" type="number" min="${p.minSumAssured / 1000000}" max="${Math.min(p.maxSumAssured, rider && main ? main.sumAssured : p.maxSumAssured) / 1000000}" step="1" value="${(selected?.sumAssured ?? (rider ? 100000000 : 500000000)) / 1000000}" ${rider && !main ? "disabled" : ""}></label><button type="button" data-add="${esc(p.code)}" ${rider && !main ? "disabled" : ""}>${selected ? "Cập nhật mức bảo vệ" : rider ? "Thêm bổ trợ" : "Chọn sản phẩm chính"}</button></div><p class="help">Giới hạn ${money(p.minSumAssured)} – ${money(p.maxSumAssured)}.${rider ? (main ? " Bổ trợ không vượt mức bảo vệ chính trong demo." : " Chọn sản phẩm chính trước khi thêm bổ trợ.") : ""}</p></article>`;
    })
    .join("");
}
function age(date) {
  if (!date) return null;
  const [y, m, d] = date.split("-").map(Number),
    now = new Date();
  return (
    now.getFullYear() -
    y -
    (now.getMonth() + 1 < m || (now.getMonth() + 1 === m && now.getDate() < d)
      ? 1
      : 0)
  );
}
function updateSummary() {
  const a = application(),
    years = age(a.dateOfBirth);
  $("summary-name").textContent = a.fullName.trim() || "Chưa có người tham gia";
  $("summary-person").textContent =
    years === null
      ? "Thông tin sẽ cập nhật theo tờ khai."
      : `${years} tuổi · Bên mua cũng là người được bảo hiểm`;
  $("age-hint").textContent =
    years === null
      ? "Người được bảo hiểm phải từ 18 tuổi."
      : `${years} tuổi tại ngày kê khai`;
  $("cart").innerHTML = items.length
    ? items
        .map((s) => {
          const p = products.find((p) => p.code === s.productCode);
          return `<div class="summary-item"><span class="item-meta">${p?.kind === "MAIN" ? "Sản phẩm chính" : "Quyền lợi bổ trợ"}</span><strong>${esc(p?.name || s.productCode)}</strong><span class="summary-amount">${money(s.sumAssured)}</span><span class="item-meta">Số tiền bảo hiểm · 1 người</span><div class="item-actions"><button type="button" data-edit="${esc(s.productCode)}">Điều chỉnh</button><button type="button" class="remove" data-remove="${esc(s.productCode)}">Bỏ quyền lợi</button></div></div>`;
        })
        .join("")
    : '<div class="empty-cart">Chưa chọn quyền lợi.<br>Thiết kế phương án tại bước 2.</div>';
  $("summary-period").textContent = periods[a.frequency];
  $("summary-premium").textContent = currentQuote
    ? money(currentQuote.installmentPremium)
    : "Chưa tính phí";
  $("summary-fee-hint").textContent = currentQuote
    ? "Phí từ server · Biểu phí giả định DEMO-V1"
    : "Hoàn thiện tờ khai để server tính phí.";
  $("cart")
    .querySelectorAll("button")
    .forEach((b) => (b.disabled = busy));
}
function reviewBlock(title, n, pairs) {
  return `<section class="review-block"><div class="review-heading"><h3>${title}</h3><button type="button" class="text-button" data-review-edit="${n}">Chỉnh sửa</button></div><div class="review-grid">${pairs.map(([label, value, full]) => `<div ${full ? 'class="full"' : ""}><span>${label}</span><strong>${esc(value ?? "Chưa kê khai")}</strong></div>`).join("")}</div></section>`;
}
function renderReview(a = application()) {
  $("application-review").innerHTML =
    reviewBlock("Người tham gia", 1, [
      ["Bên mua / người được bảo hiểm", a.fullName],
      ["Ngày sinh", a.dateOfBirth],
      ["Điện thoại", a.phone],
      ["Nghề nghiệp", a.occupation],
      ["Thu nhập năm", money(a.annualIncome)],
    ]) +
    reviewBlock("Phương án bảo vệ", 2, [
      [
        "Thời hạn bảo hiểm / đóng phí",
        `${a.coverageYears} / ${a.paymentYears} năm`,
      ],
      ["Định kỳ đóng phí", `Mỗi ${periods[a.frequency]}`],
      [
        "Quyền lợi đã chọn",
        items
          .map(
            (s) =>
              `${products.find((p) => p.code === s.productCode)?.name || s.productCode}: ${money(s.sumAssured)}`,
          )
          .join("\n"),
        true,
      ],
    ]) +
    reviewBlock("Kê khai sức khỏe và thụ hưởng", 3, [
      [
        "Sức khỏe",
        a.healthAnswer === "YES"
          ? "Có thông tin cần thẩm định"
          : "Không theo câu hỏi minh họa",
      ],
      [
        "Chi tiết sức khỏe",
        a.healthAnswer === "YES"
          ? a.healthDetails
          : "Không có thông tin bổ sung",
      ],
      [
        "Người thụ hưởng",
        a.beneficiaries
          .map((b) => `${b.fullName} · ${b.relationship} · ${b.percentage}%`)
          .join("\n"),
        true,
      ],
    ]);
}
function lineTable(lines) {
  return `<div class="table-wrap"><table><thead><tr><th>Quyền lợi</th><th>Số tiền bảo hiểm</th><th>Phí tạm tính / kỳ</th></tr></thead><tbody>${lines.map((l) => `<tr><td><strong>${esc(l.productName)}</strong><br><small>${l.kind === "MAIN" ? "Sản phẩm chính" : "Bổ trợ"} · ${esc(l.tariffVersion)}</small></td><td>${money(l.sumAssured)}</td><td>${money(l.installmentPremium)}</td></tr>`).join("")}</tbody></table></div>`;
}
function showQuote(q) {
  currentQuote = q;
  $("quote-content").innerHTML =
    `<div class="quote-amount"><span>Tổng phí tạm tính / ${periods[q.application.frequency]}</span><strong>${money(q.installmentPremium)}</strong><small>Phí quy năm: ${money(q.annualPremium)} · Biểu phí giả định</small></div><p><strong>${esc(q.application.fullName)}</strong> · ${age(q.application.dateOfBirth)} tuổi · Thời hạn ${q.application.coverageYears} năm</p>${lineTable(q.lines)}<p class="help">Phí kỳ làm tròn đến đồng theo từng quyền lợi. Tổng các kỳ có thể chênh lệch nhỏ so với phí quy năm.</p><div class="review-grid"><div><span>Người thụ hưởng</span><strong>${esc(q.application.beneficiaries.map((b) => b.fullName + ": " + b.percentage + "%").join("\n"))}</strong></div><div><span>Kê khai sức khỏe</span><strong>${q.application.healthAnswer === "YES" ? "Cần thẩm định chi tiết sức khỏe" : "Chờ thẩm định hồ sơ"}</strong></div></div>`;
  $("disclosure").textContent = q.disclosure;
  $("demo-tools").hidden = !demoEnabled;
  $("evidence").innerHTML = "";
  updateSummary();
  tickQuote();
}
function tickQuote() {
  if (step !== 5 || !currentQuote) return;
  const remaining = Math.max(
    0,
    Math.floor((Date.parse(currentQuote.expiresAt) - Date.now()) / 1000),
  );
  $("quote-clock").textContent = remaining
    ? `Bản xác nhận còn hiệu lực ${Math.floor(remaining / 60)} phút ${String(remaining % 60).padStart(2, "0")} giây. Kiểm tra thông tin trước khi gửi.`
    : "Bản xác nhận đã hết hạn. Quay lại bước 4 để tính và xác nhận lại phí.";
  $("quote-clock").classList.toggle("expired", !remaining);
  $("submit-application").disabled = busy || !remaining;
  $("demo-rollback").disabled = busy || !remaining;
}
async function loadHistory() {
  const rows = await api("/orders");
  $("history-count").textContent = rows.length;
  $("history").innerHTML = rows.length
    ? `<div class="table-wrap"><table><thead><tr><th>Mã yêu cầu</th><th>Trạng thái</th><th>Phí / kỳ</th><th>Tra cứu</th></tr></thead><tbody>${rows.map((r) => `<tr><td>${esc(r.applicationNumber)}</td><td><span class="badge">Chờ thẩm định</span><br><small>Chưa thu phí</small></td><td>${money(r.installmentPremium)}</td><td><button type="button" class="text-button" data-detail="${esc(r.applicationNumber)}">Chi tiết</button></td></tr>`).join("")}</tbody></table></div>`
    : '<p class="help">Chưa có yêu cầu do bạn lập.</p>';
}
function showWorkspace() {
  $("application-workspace").hidden = false;
  $("result").hidden = true;
  $("history-panel").hidden = true;
  $("nav-application").classList.add("active");
  $("nav-history").classList.remove("active");
}
function showHistory() {
  $("application-workspace").hidden = true;
  $("result").hidden = true;
  $("history-panel").hidden = false;
  $("nav-history").classList.add("active");
  $("nav-application").classList.remove("active");
}
async function detail(number, success = false) {
  const d = await api("/orders/" + encodeURIComponent(number));
  $("application-workspace").hidden = true;
  $("history-panel").hidden = true;
  $("result").hidden = false;
  $("result").innerHTML =
    `${success ? '<div class="success-symbol" aria-hidden="true">✓</div>' : ""}<p class="eyebrow">${success ? "ĐÃ TIẾP NHẬN YÊU CẦU" : "CHI TIẾT YÊU CẦU"}</p><h2>Hồ sơ đang chờ thẩm định</h2><p>Đã ghi nhận thông tin và các quyền lợi trong yêu cầu. Chưa thu phí, chưa phát hành hợp đồng hoặc xác nhận hiệu lực bảo hiểm.</p><div class="receipt-number"><small>Mã yêu cầu</small><br><strong>${esc(d.receipt.applicationNumber)}</strong></div><div class="status-timeline"><div><strong>01 · Tiếp nhận</strong>Đã lưu yêu cầu và chi tiết</div><div><strong>02 · Thẩm định</strong>Chờ quy trình xử lý tiếp theo</div><div><strong>03 · Phát hành</strong>Chưa thực hiện trong module</div></div><h3>${esc(d.fullName)}</h3><p class="help">${esc(d.healthReview)}</p>${lineTable(d.lines)}<h3>Người thụ hưởng</h3><p>${d.beneficiaries.map((b) => `${esc(b.fullName)} · ${esc(b.relationship)} · ${b.percentage}%`).join("<br>")}</p><div class="result-actions"><button type="button" id="new-application">${success ? "Lập yêu cầu mới" : "Trở lại tờ khai đang lập"}</button><button type="button" class="secondary" id="view-history">Xem các yêu cầu đã gửi</button></div>`;
  $("new-application").onclick = () => {
    showWorkspace();
    goTo(step);
    clearMessage();
  };
  $("view-history").onclick = () =>
    withBusy(async () => {
      await loadHistory();
      showHistory();
    });
  $("result").scrollIntoView({ block: "start", behavior: scrollBehavior() });
}
async function submit(failurePoint = "NONE") {
  if (!currentQuote || Date.parse(currentQuote.expiresAt) <= Date.now())
    throw new Error("Bản xác nhận đã hết hạn. Quay lại bước 4 để tính phí.");
  await flushDraft();
  const quoteId = currentQuote.id;
  const before = failurePoint !== "NONE" ? await api("/evidence") : null;
  try {
    const receipt = await api("/submit", "POST", { quoteId, failurePoint });
    currentQuote = null;
    items = await api("/cart");
    clearTimeout(draftTimer);
    lastSaved = "";
    form.reset();
    $("beneficiaries").innerHTML = "";
    beneficiary();
    healthVisibility();
    visited = 1;
    goTo(1, false);
    renderCatalog();
    $("draft-state").textContent = "Đã gửi · Phiên nháp đã xóa";
    await loadHistory();
    await detail(receipt.applicationNumber, true);
    clearMessage();
  } catch (e) {
    if (e.code === "DEMO_ROLLBACK" && before) {
      const after = await api("/evidence");
      items = await api("/cart");
      updateSummary();
      const equal = Object.keys(before).every((k) => before[k] === after[k]);
      const labels = {
        orders: "nb_order",
        details: "nb_order_detail",
        beneficiaries: "nb_beneficiary",
        audits: "nb_order_audit",
      };
      $("evidence").innerHTML =
        `<div class="evidence-success"><h3>${equal ? "Rollback: không có dữ liệu lưu dở" : "Cần kiểm tra dữ liệu"}</h3><div class="table-wrap"><table><thead><tr><th>Bảng MySQL</th><th>Trước</th><th>Sau lỗi</th></tr></thead><tbody>${Object.keys(
          labels,
        )
          .map(
            (k) =>
              `<tr><td>${labels[k]}</td><td>${before[k]}</td><td>${after[k]}</td></tr>`,
          )
          .join(
            "",
          )}</tbody></table></div><p>Phương án còn ${items.length} quyền lợi. Tờ khai và bản xác nhận vẫn được giữ để gửi lại.</p></div>`;
      $("evidence").scrollIntoView({
        block: "center",
        behavior: scrollBehavior(),
      });
      message(
        "Đã thử lỗi. Kiểm tra bảng đối chiếu rồi dùng nút gửi bình thường để tiếp tục.",
      );
      return;
    }
    if (e.code === "QUOTE_CHANGED") {
      currentQuote = null;
      visited = 4;
      goTo(4);
    }
    throw e;
  }
}
async function remove(code) {
  items = await api("/cart/" + encodeURIComponent(code), "DELETE");
  for (const key of ["truthfulDeclaration", "termsAcknowledged"])
    form.elements[key].checked = false;
  await flushDraft();
  invalidate();
  visited = Math.min(visited, 2);
  renderCatalog();
  goTo(2);
  message(
    "Đã bỏ quyền lợi và các bổ trợ phụ thuộc (nếu có). Vui lòng kiểm tra lại phương án.",
  );
}
form.addEventListener("submit", (e) => {
  e.preventDefault();
  if (step < 5) withBusy(next);
});
const confirmations = new Set(["truthfulDeclaration", "termsAcknowledged"]);
form.addEventListener("input", (e) => {
  healthVisibility();
  updateBeneficiaries();
  scheduleDraft(
    !confirmations.has(e.target.name) && e.target.name !== "dataConsent",
  );
  updateSummary();
});
form.addEventListener("change", (e) => {
  healthVisibility();
  updateBeneficiaries();
  scheduleDraft(
    !confirmations.has(e.target.name) && e.target.name !== "dataConsent",
  );
});
$("next-button").onclick = () => withBusy(next);
$("back-button").onclick = () => {
  clearMessage();
  goTo(step - 1);
};
$("steps").onclick = (e) => {
  const b = e.target.closest("[data-goto]");
  if (b && !busy && Number(b.dataset.goto) <= visited) {
    clearMessage();
    goTo(Number(b.dataset.goto));
  }
};
$("application-review").onclick = (e) => {
  const b = e.target.closest("[data-review-edit]");
  if (b && !busy) goTo(Number(b.dataset.reviewEdit));
};
$("add-beneficiary").onclick = () => {
  beneficiary({ percentage: 0 });
  scheduleDraft();
};
$("beneficiaries").onclick = (e) => {
  const b = e.target.closest("[data-remove-beneficiary]");
  if (b && !busy) {
    b.closest(".beneficiary").remove();
    updateBeneficiaries();
    scheduleDraft();
  }
};
$("catalog").onclick = (e) => {
  const b = e.target.closest("[data-add]");
  if (!b || busy) return;
  const input = $("sum-" + b.dataset.add);
  if (!input.reportValidity()) return;
  withBusy(async () => {
    for (const key of confirmations) form.elements[key].checked = false;
    await flushDraft();
    items = await api("/cart", "PUT", {
      productCode: b.dataset.add,
      sumAssured: Number(input.value) * 1000000,
      quantity: 1,
    });
    invalidate();
    renderCatalog();
    message(
      "Đã cập nhật phương án. Mức bảo vệ được thể hiện trong phần tóm tắt.",
    );
  });
};
$("cart").onclick = (e) => {
  if (busy) return;
  const edit = e.target.closest("[data-edit]");
  if (edit) {
    goTo(2);
    $("sum-" + edit.dataset.edit).focus();
    return;
  }
  const b = e.target.closest("[data-remove]");
  if (!b) return;
  const p = products.find((p) => p.code === b.dataset.remove);
  if (
    p?.kind === "MAIN" &&
    items.some(
      (s) =>
        products.find((p) => p.code === s.productCode)?.requiredMainCode ===
        p.code,
    )
  ) {
    pendingRemove = p.code;
    $("remove-dialog").showModal();
  } else withBusy(() => remove(b.dataset.remove));
};
$("cancel-remove").onclick = () => $("remove-dialog").close();
$("confirm-remove").onclick = () => {
  const code = pendingRemove;
  $("remove-dialog").close();
  withBusy(() => remove(code));
};
$("submit-application").onclick = () => withBusy(() => submit());
$("demo-rollback").onclick = () =>
  withBusy(() => submit($("failure-point").value));
$("nav-application").onclick = () => {
  if (!busy) {
    showWorkspace();
    goTo(step);
    clearMessage();
  }
};
$("nav-history").onclick = () =>
  withBusy(async () => {
    await flushDraft();
    await loadHistory();
    showHistory();
    clearMessage();
  });
$("refresh-history").onclick = () => withBusy(loadHistory);
$("history").onclick = (e) => {
  const b = e.target.closest("[data-detail]");
  if (b) withBusy(() => detail(b.dataset.detail));
};
$("fill-demo").onclick = () => {
  if (!demoEnabled || busy) return;
  const dob = new Date();
  dob.setFullYear(dob.getFullYear() - 30);
  restore({
    fullName: "Nguyễn Minh An (mẫu)",
    dateOfBirth: dob.toLocaleDateString("en-CA"),
    phone: "0900000001",
    occupation: "Nhân viên văn phòng (mẫu)",
    annualIncome: 240000000,
    coverageYears: 20,
    frequency: "ANNUAL",
    selfInsured: false,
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
    truthfulDeclaration: false,
    termsAcknowledged: false,
    dataConsent: false,
  });
  showWorkspace();
  visited = 1;
  goTo(1);
  scheduleDraft();
  message(
    "Đã điền dữ liệu giả định. Hãy đọc và tự đánh dấu các xác nhận trước khi tiếp tục.",
  );
};
setInterval(tickQuote, 1000);
(async () => {
  try {
    const b = await api("/bootstrap");
    csrf = b.csrfToken;
    demoEnabled = b.demoFailuresEnabled;
    $("demo-shortcuts").hidden = !demoEnabled;
    products = await api("/products");
    items = await api("/cart");
    beneficiary();
    const draft = await api("/draft");
    if (draft) {
      restore(draft);
      lastSaved = JSON.stringify(application());
    }
    renderCatalog();
    healthVisibility();
    updateBeneficiaries();
    const q = await api("/quote");
    if (q) {
      showQuote(q);
      visited = 5;
      goTo(5, false);
    } else {
      const savedStep = draft
        ? Math.min(
            4,
            Math.max(1, Number(sessionStorage.getItem("enrollment.step")) || 1),
          )
        : 1;
      visited = savedStep;
      goTo(savedStep, false);
    }
    $("draft-state").textContent = draft
      ? "Đã khôi phục nháp trong phiên"
      : "Bản nháp trong phiên đăng nhập";
    await loadHistory();
    initialized = true;
    busy = false;
    bootControls.forEach(([el, disabled]) => {
      if (el.isConnected) el.disabled = disabled;
    });
    renderCatalog();
    renderSteps();
    updateBeneficiaries();
    updateSummary();
    tickQuote();
    document.querySelector("main").setAttribute("aria-busy", "false");
  } catch (e) {
    $("draft-state").textContent = "Chưa kết nối được";
    message(e.message, true);
  }
})();
