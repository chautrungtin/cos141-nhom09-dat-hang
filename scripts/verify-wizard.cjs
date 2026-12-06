// End-to-end against a disposable test database. Never point this at a live service.
const { chromium } = require(process.env.PLAYWRIGHT_MODULE || "playwright");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const base = process.env.TEST_APP_URL || "http://127.0.0.1:5108";
if (!/^http:\/\/(127\.0\.0\.1|localhost):5108$/.test(base))
  throw new Error("Use isolated test app port 5108.");
const evidence = path.resolve(process.env.EVIDENCE_DIR || "docs/minh-chung-v3");
fs.mkdirSync(evidence, { recursive: true });
(async () => {
  const browser = await chromium.launch({
    headless: true,
    executablePath:
      process.env.CHROME_PATH ||
      "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
  });
  try {
    const context = await browser.newContext({
      viewport: { width: 1440, height: 1000 },
    });
    for (let attempt = 0; attempt < 30; attempt++) {
      try { if ((await context.request.get(base + '/thamgia.html', {timeout:1000})).ok()) break; } catch (_) {}
      if (attempt === 29) throw new Error('Test application is not ready on port 5108.');
      await new Promise(resolve => setTimeout(resolve,200));
    }
    const page = await context.newPage();
    const errors = [],
      checks = [];
    page.on("pageerror", (e) => errors.push(e.message));
    const check = (name, value) => {
      assert.ok(value, name);
      checks.push(name);
    };
    async function screenshot(name) {
      await page.evaluate(() => scrollTo({ top: 0, behavior: "instant" }));
      await page.screenshot({
        path: path.join(evidence, name + ".png"),
        fullPage: true,
      });
    }
    async function step(n) {
      await page
        .locator(`.step-panel[data-step="${n}"]`)
        .waitFor({ state: "visible" });
      await page.waitForFunction(
        () => !document.querySelector("#next-button").disabled,
      );
    }
    async function next(n) {
      await page.locator("#next-button").click();
      await step(n);
    }
    async function api(route, method = "GET", body) {
      return page.evaluate(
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
    await page.emulateMedia({reducedMotion:"reduce"});
    await page.addInitScript(() => {
      window.__motionScrolls = [];
      const nativeScroll = Element.prototype.scrollIntoView;
      Element.prototype.scrollIntoView = function(options) {
        window.__motionScrolls.push(options?.behavior);
        return nativeScroll.call(this, options);
      };
    });
    await page.goto(base + "/dangnhap.html");
    await page.locator("#tenDangNhap").fill("admin");
    await page.locator("#matKhau").fill("admin123");
    await page.locator("#btnDangNhap").click();
    await page.waitForURL("**/index.html");
    await page.goto(base + "/thamgia.html");
    await step(1);
    await page.locator("#next-button").click();
    check(
      "Empty profile cannot advance",
      await page.locator('[data-step="1"]').isVisible(),
    );
    await page.locator("#fill-demo").click();
    await page.locator('[name="selfInsured"]').check();
    await page.locator('[name="dataConsent"]').check();
    await page.waitForFunction(
      () =>
        document.querySelector("#draft-state").textContent ===
        "Đã lưu nháp trong phiên",
    );
    check(
      "Draft is saved after data consent",
      (await api("/draft")).status === 200,
    );
    await page.locator('[name="dataConsent"]').uncheck();
    await page.waitForFunction(() =>
      document
        .querySelector("#draft-state")
        .textContent.includes("Chưa lưu nháp"),
    );
    check(
      "Revoking consent deletes session draft",
      (await api("/draft")).status === 204,
    );
    await page.locator('[name="dataConsent"]').check();
    await screenshot("01-thong-tin");
    check('Initialization and sample fill keep one beneficiary', await page.locator('.beneficiary').count() === 1);
    await next(2);
    check(
      "Rider requires main before adding",
      await page.locator('[data-add="DEMO-ACCIDENT"]').isDisabled(),
    );
    await page.locator('[data-add="DEMO-LIFE"]').click();
    await page.locator('#cart [data-remove="DEMO-LIFE"]').waitFor();
    await page.locator('[data-add="DEMO-ACCIDENT"]').click();
    await page.locator('#cart [data-remove="DEMO-ACCIDENT"]').waitFor();
    await page.locator("#sum-DEMO-LIFE").fill("600");
    await page.locator("#next-button").click();
    await page
      .getByRole("alert")
      .filter({ hasText: "chưa được áp dụng" })
      .waitFor();
    check(
      "Unapplied coverage change blocks next",
      await page.locator('[data-step="2"]').isVisible(),
    );
    await page.locator("#sum-DEMO-LIFE").fill("500");
    await next(3);
    await page.locator("#back-button").click();
    await step(2);
    await screenshot("02-phuong-an");
    await next(3);
    await page.locator('[data-field="percentage"]').fill("90");
    await page.locator("#next-button").click();
    await page.getByRole("alert").filter({ hasText: "100%" }).waitFor();
    check(
      "Server rejects beneficiary total 90%",
      await page.locator('[data-step="3"]').isVisible(),
    );
    await page.locator('[data-field="percentage"]').fill("100");
    await page.locator('[name="healthAnswer"]').selectOption("YES");
    await page.locator("#next-button").click();
    check(
      "Health YES needs details",
      await page.locator('[data-step="3"]').isVisible(),
    );
    await page
      .locator('[name="healthDetails"]')
      .fill("Thông tin sức khỏe giả định, chuyển thẩm định chi tiết.");
    await screenshot("03-ke-khai");
    await next(4);
    check(
      "Review includes health declaration",
      (await page.locator("#application-review").innerText()).includes(
        "Thông tin sức khỏe giả định",
      ),
    );
    for (const n of ["truthfulDeclaration", "termsAcknowledged"])
      await page.locator(`[name="${n}"]`).check();
    await screenshot("04-kiem-tra");
    await next(5);
    check(
      "Server quote is 6.2 million",
      (await api("/quote")).body.installmentPremium === 6200000,
    );
    await screenshot("05-xac-nhan");
    await page.locator("#demo-tools summary").click();
    const before = (await api("/evidence")).body;
    await page.locator("#demo-rollback").click();
    await page
      .getByRole("heading", { name: "Rollback: không có dữ liệu lưu dở" })
      .waitFor();
    check(
      "Actual MySQL rollback keeps all four counts",
      JSON.stringify((await api("/evidence")).body) === JSON.stringify(before),
    );
    check(
      "Rollback keeps both cart items",
      (await api("/cart")).body.length === 2,
    );
    check(
      "Rollback keeps draft",
      (await api("/draft")).body.fullName.includes("Nguyễn Minh An"),
    );
    await page
      .locator("#evidence")
      .screenshot({ path: path.join(evidence, "06-rollback.png") });
    await page.reload();
    await page.locator('[data-step="5"]').waitFor({ state: "visible" });
    check(
      "Reload resumes quote and full draft",
      (await page.locator("#quote-content").innerText()).includes("6.200.000"),
    );
    await page.locator('[data-goto="1"]').click();
    await page.locator('[name="phone"]').fill("0900000002");
    await page.waitForFunction(
      () =>
        document.querySelector("#draft-state").textContent ===
        "Đã lưu nháp trong phiên",
    );
    check(
      "Editing draft invalidates server quote",
      (await api("/quote")).status === 204,
    );
    await next(2);
    await next(3);
    await next(4);
    check(
      "Editing requires renewed declarations",
      !(await page.locator('[name="truthfulDeclaration"]').isChecked()),
    );
    for (const n of ["truthfulDeclaration", "termsAcknowledged"])
      await page.locator(`[name="${n}"]`).check();
    await next(5);
    const q = (await api("/quote")).body;
    const beforeCommit = (await api("/evidence")).body;
    await page.locator("#submit-application").click();
    await page
      .getByRole("heading", { name: "Hồ sơ đang chờ thẩm định" })
      .waitFor();
    await screenshot("07-tiep-nhan");
    check(
      "Commit clears cart and draft",
      (await api("/cart")).body.length === 0 &&
        (await api("/draft")).status === 204,
    );
    const afterCommit = (await api("/evidence")).body;
    for (const [key, delta] of Object.entries({
      orders: 1,
      details: 2,
      beneficiaries: 1,
      audits: 1,
    }))
      check(
        "Commit delta " + key,
        afterCommit[key] - beforeCommit[key] === delta,
      );
    const replay = await api("/submit", "POST", {
      quoteId: q.id,
      failurePoint: "NONE",
    });
    check(
      "Replaying quote returns same request without duplicate",
      replay.status === 200 &&
        JSON.stringify((await api("/evidence")).body) ===
          JSON.stringify(afterCommit),
    );
    await page.locator("#new-application").click();
    await step(1);
    check(
      "New application has no old personal details or consent",
      (await page.locator('[name="fullName"]').inputValue()) === "" &&
        !(await page.locator('[name="selfInsured"]').isChecked()),
    );
    await page.locator("#fill-demo").click();
    await page.locator('[name="selfInsured"]').check();
    await page.locator('[name="dataConsent"]').check();
    await next(2);
    await page.locator('[data-add="DEMO-LIFE"]').click();
    await page.locator('#cart [data-remove="DEMO-LIFE"]').waitFor();
    await page.locator('[data-add="DEMO-ACCIDENT"]').click();
    await page.locator('#cart [data-remove="DEMO-ACCIDENT"]').waitFor();
    await page.locator('#cart [data-remove="DEMO-LIFE"]').click();
    await page.locator("#remove-dialog").waitFor({ state: "visible" });
    await page.locator("#cancel-remove").click();
    check(
      "Cancel removal preserves cart",
      (await api("/cart")).body.length === 2,
    );
    await page.locator('#cart [data-remove="DEMO-LIFE"]').click();
    await page.locator("#confirm-remove").click();
    await page.waitForFunction(
      () => !document.querySelector("#cart [data-remove]"),
    );
    check(
      "Removing main removes dependent rider",
      (await api("/cart")).body.length === 0,
    );
    await page.locator("#nav-history").click();
    await page.locator("#history-panel").waitFor({ state: "visible" });
    await page.locator("#history [data-detail]").first().click();
    await page.locator("#result").waitFor({ state: "visible" });
    check(
      "History detail shows saved coverage and pending state",
      (await page.locator("#result").innerText()).includes("Chưa thu phí"),
    );
    await page.locator("#new-application").click();
    await step(2);
    await page.locator('[data-add="DEMO-LIFE"]').click();
    await page.locator('#cart [data-remove="DEMO-LIFE"]').waitFor();
    await page.setViewportSize({ width: 390, height: 844 });
    await screenshot("08-mobile-phuong-an");
    check(
      "Mobile has no document horizontal overflow",
      await page.evaluate(
        () => document.documentElement.scrollWidth <= innerWidth,
      ),
    );
    await next(3);
    await screenshot("09-mobile-ke-khai");
    check(
      "Mobile declaration has no horizontal overflow",
      await page.evaluate(
        () => document.documentElement.scrollWidth <= innerWidth,
      ),
    );
    check("Reduced motion uses auto for every programmatic scroll", await page.evaluate(() => window.__motionScrolls.length > 0 && window.__motionScrolls.every(v => v === "auto")));
    check("Reduced motion disables panel animation and button transitions", await page.evaluate(() => getComputedStyle(document.querySelector('.step-panel:not([hidden])')).animationName === "none" && getComputedStyle(document.querySelector('#next-button')).transitionDuration === "0s"));
    check("Current step and progress agree", await page.evaluate(() => document.querySelector('#journey-progress').value === 2 && document.querySelector('#journey-position').textContent.includes('3')));
    await page.emulateMedia({reducedMotion:"no-preference"});
    check("Normal motion retains intentional step animation", await page.evaluate(() => getComputedStyle(document.querySelector('.step-panel:not([hidden])')).animationName === "panel-in"));
    await page.emulateMedia({reducedMotion:"reduce"});
    check("Action bar follows fields without covering them", await page.evaluate(() => { const panel=document.querySelector('.step-panel:not([hidden])').getBoundingClientRect(); const bar=document.querySelector('.action-bar').getBoundingClientRect(); return bar.top >= panel.bottom; }));
    check("No uncaught browser errors", errors.length === 0);
    const report = {
      checks,
      passed: checks.length,
      errors,
      beforeRollback: before,
      afterCommit,
      viewportChecks: [1440, 390],
    };
    fs.writeFileSync(
      path.join(evidence, "browser-report.json"),
      JSON.stringify(report, null, 2),
    );
    console.log(JSON.stringify(report, null, 2));
  } finally {
    await browser.close();
  }
})().catch((e) => {
  console.error(e);
  process.exitCode = 1;
});
