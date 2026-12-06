package com.hosobaohiem.web.enrollment;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.*;
import com.hosobaohiem.web.db.*;
import com.hosobaohiem.web.infrastructure.SessionContext;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;

/** No surrounding test transaction: service proxy must actually commit/rollback. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EnrollmentIntegrationTest {
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper mapper;
  @Autowired OrderRepository orders;
  @Autowired DetailRepository details;
  @Autowired BeneficiaryRepository beneficiaries;
  @Autowired AuditRepository audits;
  @Autowired ProductRepository products;
  MockHttpSession session;
  String csrf;

  @BeforeEach
  void setup() throws Exception {
    audits.deleteAll();
    beneficiaries.deleteAll();
    details.deleteAll();
    orders.deleteAll();
    for (var p : products.findAll()) {
      p.active = true;
      p.ratePerThousand = new BigDecimal(p.kind.equals("MAIN") ? "12" : "2");
      products.saveAndFlush(p);
    }
    Database.khoiTao();
    session = new MockHttpSession();
    session.setAttribute(SessionContext.SESSION_USER, "admin");
    csrf =
        json(mvc.perform(get("/api/enrollment/bootstrap").session(session))
                .andExpect(status().isOk())
                .andReturn())
            .get("csrfToken")
            .asText();
  }

  JsonNode json(MvcResult r) throws Exception {
    return mapper.readTree(r.getResponse().getContentAsString());
  }

  Map<String, Object> application() {
    Map<String, Object> a = new LinkedHashMap<>();
    a.put("fullName", "Khách mẫu Nguyễn An");
    a.put("dateOfBirth", LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).minusYears(30).toString());
    a.put("phone", "0900000001");
    a.put("occupation", "Nhân viên văn phòng");
    a.put("annualIncome", 240000000);
    a.put("coverageYears", 20);
    a.put("paymentYears", 20);
    a.put("frequency", "ANNUAL");
    a.put("selfInsured", true);
    a.put("healthAnswer", "NO");
    a.put("healthDetails", "");
    a.put(
        "beneficiaries",
        List.of(
            Map.of(
                "fullName",
                "Người thụ hưởng mẫu",
                "dateOfBirth",
                "1997-01-01",
                "relationship",
                "Vợ/chồng",
                "percentage",
                100)));
    a.put("truthfulDeclaration", true);
    a.put("termsAcknowledged", true);
    a.put("dataConsent", true);
    return a;
  }

  ResultActions putSelection(String code, int quantity) throws Exception {
    return mvc.perform(
        put("/api/enrollment/cart")
            .session(session)
            .header("X-CSRF-Token", csrf)
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                mapper.writeValueAsString(
                    Map.of(
                        "productCode",
                        code,
                        "sumAssured",
                        code.equals("DEMO-LIFE") ? 500000000 : 100000000,
                        "quantity",
                        quantity))));
  }

  ResultActions quote(Map<String, Object> a) throws Exception {
    return mvc.perform(
        post("/api/enrollment/quote")
            .session(session)
            .header("X-CSRF-Token", csrf)
            .contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(a)));
  }

  String prepare() throws Exception {
    putSelection("DEMO-LIFE", 1).andExpect(status().isOk());
    putSelection("DEMO-ACCIDENT", 1).andExpect(status().isOk());
    return json(quote(application()).andExpect(status().isOk()).andReturn()).get("id").asText();
  }

  ResultActions submit(String q, String failure) throws Exception {
    return mvc.perform(
        post("/api/enrollment/submit")
            .session(session)
            .header("X-CSRF-Token", csrf)
            .contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(Map.of("quoteId", q, "failurePoint", failure))));
  }

  void assertEmpty() {
    assertThat(orders.count()).isZero();
    assertThat(details.count()).isZero();
    assertThat(beneficiaries.count()).isZero();
    assertThat(audits.count()).isZero();
  }

  @Test
  void successStoresSnapshotAndDoesNotIssuePolicyOrCollectPayment() throws Exception {
    String q = prepare();
    submit(q, "NONE")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("SUBMITTED_PENDING_REVIEW"))
        .andExpect(jsonPath("$.paymentStatus").value("NOT_COLLECTED"))
        .andExpect(jsonPath("$.installmentPremium").value(6200000));
    assertThat(orders.count()).isEqualTo(1);
    assertThat(details.count()).isEqualTo(2);
    assertThat(beneficiaries.count()).isEqualTo(1);
    assertThat(audits.count()).isEqualTo(1);
    assertThat(orders.findAll().get(0).consentVersion).isEqualTo("SEMINAR-CONSENT-V1");
    mvc.perform(get("/api/enrollment/cart").session(session))
        .andExpect(jsonPath("$.length()").value(0));
    String number = orders.findAll().get(0).applicationNumber;
    mvc.perform(get("/api/enrollment/orders/" + number).session(session))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.lines[0].productCode").isNotEmpty());
  }

  @ParameterizedTest
  @ValueSource(strings = {"AFTER_HEADER", "AFTER_FIRST_DETAIL"})
  void realRollbackLeavesNoPartialRowsAndCartCanRetry(String failure) throws Exception {
    String q = prepare();
    submit(q, failure)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("DEMO_ROLLBACK"));
    assertEmpty();
    mvc.perform(get("/api/enrollment/cart").session(session))
        .andExpect(jsonPath("$.length()").value(2));
    submit(q, "NONE").andExpect(status().isOk());
    assertThat(orders.count()).isEqualTo(1);
    assertThat(details.count()).isEqualTo(2);
  }

  @Test
  void duplicateSubmitReturnsOriginalApplication() throws Exception {
    String q = prepare();
    String number =
        json(submit(q, "NONE").andExpect(status().isOk()).andReturn())
            .get("applicationNumber")
            .asText();
    submit(q, "NONE")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.applicationNumber").value(number));
    assertThat(orders.count()).isEqualTo(1);
  }

  @Test
  void concurrentSubmitCreatesOnlyOneApplication() throws Exception {
    String q = prepare();
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      List<Future<Integer>> results =
          pool.invokeAll(
              List.of(
                  () -> submit(q, "NONE").andReturn().getResponse().getStatus(),
                  () -> submit(q, "NONE").andReturn().getResponse().getStatus()));
      for (Future<Integer> r : results) assertThat(r.get()).isEqualTo(200);
    } finally {
      pool.shutdownNow();
    }
    assertThat(orders.count()).isEqualTo(1);
    assertThat(details.count()).isEqualTo(2);
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -1, 2})
  void quantityMustBeOne(int n) throws Exception {
    putSelection("DEMO-LIFE", n).andExpect(status().isBadRequest());
    assertEmpty();
  }

  @Test
  void unknownProductRejected() throws Exception {
    putSelection("UNKNOWN", 1).andExpect(status().isBadRequest());
    assertEmpty();
  }

  @Test
  void inactiveProductRejected() throws Exception {
    var p = products.findById("DEMO-LIFE").orElseThrow();
    p.active = false;
    products.saveAndFlush(p);
    putSelection("DEMO-LIFE", 1).andExpect(status().isBadRequest());
  }

  @Test
  void riderRequiresMain() throws Exception {
    putSelection("DEMO-ACCIDENT", 1);
    quote(application()).andExpect(status().isBadRequest());
    assertEmpty();
  }

  @Test
  void emptyCartRejected() throws Exception {
    quote(application()).andExpect(status().isBadRequest());
    assertEmpty();
  }

  @Test
  void beneficiaryPercentMustTotal100() throws Exception {
    putSelection("DEMO-LIFE", 1);
    var a = application();
    a.put(
        "beneficiaries",
        List.of(
            Map.of(
                "fullName",
                "Mẫu",
                "dateOfBirth",
                "1990-01-01",
                "relationship",
                "Anh",
                "percentage",
                90)));
    quote(a).andExpect(status().isBadRequest());
    assertEmpty();
  }

  @Test
  void adultScopeEnforced() throws Exception {
    putSelection("DEMO-LIFE", 1);
    var a = application();
    a.put("dateOfBirth", LocalDate.now().minusYears(17).toString());
    quote(a).andExpect(status().isBadRequest());
  }

  @Test
  void purchaseForOtherPersonNotPretendedSupported() throws Exception {
    putSelection("DEMO-LIFE", 1);
    var a = application();
    a.put("selfInsured", false);
    quote(a).andExpect(status().isBadRequest());
  }

  @Test
  void healthDisclosureIsReviewedRatherThanAutomaticallyRejected() throws Exception {
    putSelection("DEMO-LIFE", 1);
    var a = application();
    a.put("healthAnswer", "YES");
    a.put("healthDetails", "Đang theo dõi sức khỏe, dữ liệu giả định.");
    String q = json(quote(a).andExpect(status().isOk()).andReturn()).get("id").asText();
    submit(q, "NONE")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("SUBMITTED_PENDING_REVIEW"));
  }

  @Test
  void healthYesNeedsDetails() throws Exception {
    putSelection("DEMO-LIFE", 1);
    var a = application();
    a.put("healthAnswer", "YES");
    quote(a).andExpect(status().isBadRequest());
  }

  @ParameterizedTest
  @ValueSource(strings = {"truthfulDeclaration", "termsAcknowledged", "dataConsent"})
  void confirmationsRequired(String key) throws Exception {
    putSelection("DEMO-LIFE", 1);
    var a = application();
    a.put(key, false);
    quote(a).andExpect(status().isBadRequest());
  }

  @Test
  void forgedBrowserPriceIsNeverUsed() throws Exception {
    putSelection("DEMO-LIFE", 1);
    var a = application();
    a.put("totalAmount", 1);
    a.put("installmentPremium", 1);
    var q = json(quote(a).andExpect(status().isOk()).andReturn());
    assertThat(q.get("installmentPremium").decimalValue()).isEqualByComparingTo("6000000");
  }

  @Test
  void changedTariffRequiresNewConfirmation() throws Exception {
    String q = prepare();
    var p = products.findById("DEMO-LIFE").orElseThrow();
    p.ratePerThousand = new BigDecimal("15");
    products.saveAndFlush(p);
    submit(q, "NONE").andExpect(status().isConflict());
    assertEmpty();
  }

  @Test
  void cartChangeInvalidatesQuote() throws Exception {
    String q = prepare();
    mvc.perform(
        delete("/api/enrollment/cart/DEMO-ACCIDENT").session(session).header("X-CSRF-Token", csrf));
    submit(q, "NONE").andExpect(status().isConflict());
    assertEmpty();
  }

  @Test
  void missingCsrfRejected() throws Exception {
    mvc.perform(
            put("/api/enrollment/cart")
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void anonymousRejected() throws Exception {
    mvc.perform(get("/api/enrollment/bootstrap")).andExpect(status().isUnauthorized());
  }

  @Test
  void sessionsAndOwnersAreIsolated() throws Exception {
    String q = prepare();
    String number =
        json(submit(q, "NONE").andExpect(status().isOk()).andReturn())
            .get("applicationNumber")
            .asText();
    Out<String> error = new Out<>();
    DatabaseTaiKhoan.dangKyTaiKhoan("seminar_test_advisor", "Test_Only_123!", "Tư vấn mẫu", error);
    MockHttpSession other = new MockHttpSession();
    other.setAttribute(SessionContext.SESSION_USER, "seminar_test_advisor");
    mvc.perform(get("/api/enrollment/cart").session(other))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));
    mvc.perform(get("/api/enrollment/orders/" + number).session(other))
        .andExpect(status().isNotFound());
    mvc.perform(get("/api/enrollment/orders").session(other))
        .andExpect(jsonPath("$.length()").value(0));
    mvc.perform(get("/api/enrollment/evidence").session(other)).andExpect(status().isForbidden());
  }

  ResultActions draft(Map<String, Object> a) throws Exception {
    return mvc.perform(
        put("/api/enrollment/draft")
            .session(session)
            .header("X-CSRF-Token", csrf)
            .contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(a)));
  }

  ResultActions stage(String step, Map<String, Object> a) throws Exception {
    return mvc.perform(
        post("/api/enrollment/validate/" + step)
            .session(session)
            .header("X-CSRF-Token", csrf)
            .contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsString(a)));
  }

  @Test
  void incompleteDraftCanResumeWithoutCreatingDatabaseRows() throws Exception {
    draft(Map.of("fullName", "Nháp chưa hoàn tất", "dataConsent", true))
        .andExpect(status().isNoContent());
    mvc.perform(get("/api/enrollment/draft").session(session))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.fullName").value("Nháp chưa hoàn tất"));
    assertEmpty();
  }

  @Test
  void draftIsIsolatedBetweenSessions() throws Exception {
    draft(application()).andExpect(status().isNoContent());
    MockHttpSession other = new MockHttpSession();
    other.setAttribute(SessionContext.SESSION_USER, "admin");
    mvc.perform(get("/api/enrollment/draft").session(other)).andExpect(status().isNoContent());
  }

  @Test
  void changingDraftInvalidatesServerQuote() throws Exception {
    String q = prepare();
    var a = application();
    a.put("phone", "0900000002");
    draft(a).andExpect(status().isNoContent());
    submit(q, "NONE").andExpect(status().isConflict());
    mvc.perform(get("/api/enrollment/quote").session(session)).andExpect(status().isNoContent());
    assertEmpty();
  }

  @Test
  void savingIdenticalDraftKeepsQuoteForRetry() throws Exception {
    String q = prepare();
    draft(application()).andExpect(status().isNoContent());
    mvc.perform(get("/api/enrollment/quote").session(session))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(q));
    submit(q, "NONE").andExpect(status().isOk());
  }

  @Test
  void commitClearsDraftButRollbackPreservesIt() throws Exception {
    String q = prepare();
    submit(q, "AFTER_FIRST_DETAIL").andExpect(status().isConflict());
    mvc.perform(get("/api/enrollment/draft").session(session))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.fullName").value("Khách mẫu Nguyễn An"));
    assertEmpty();
    submit(q, "NONE").andExpect(status().isOk());
    mvc.perform(get("/api/enrollment/draft").session(session)).andExpect(status().isNoContent());
  }

  @Test
  void profileStepDoesNotRequireLaterDeclarations() throws Exception {
    var a = application();
    a.remove("beneficiaries");
    a.remove("healthAnswer");
    a.remove("truthfulDeclaration");
    a.remove("termsAcknowledged");
    stage("profile", a).andExpect(status().isOk());
    quote(a).andExpect(status().isBadRequest());
    assertEmpty();
  }

  @Test
  void reviewStepCannotBypassConfirmations() throws Exception {
    putSelection("DEMO-LIFE", 1).andExpect(status().isOk());
    var a = application();
    a.put("truthfulDeclaration", false);
    stage("review", a).andExpect(status().isBadRequest());
    assertEmpty();
  }

  @Test
  void planStepRejectsInvalidMaturityBeforeQuote() throws Exception {
    putSelection("DEMO-LIFE", 1).andExpect(status().isOk());
    var p = products.findById("DEMO-LIFE").orElseThrow();
    int original = p.maxMaturityAge;
    try {
      p.maxMaturityAge = 45;
      products.saveAndFlush(p);
      stage("plan", application()).andExpect(status().isBadRequest());
    } finally {
      p.maxMaturityAge = original;
      products.saveAndFlush(p);
    }
    assertEmpty();
  }

  @Test
  void orphanRiderRejectedAtCartUpdate() throws Exception {
    putSelection("DEMO-ACCIDENT", 1).andExpect(status().isBadRequest());
    mvc.perform(get("/api/enrollment/cart").session(session))
        .andExpect(jsonPath("$.length()").value(0));
  }

  @Test
  void removingMainAlsoRemovesDependentRiderAndQuote() throws Exception {
    String q = prepare();
    mvc.perform(
            delete("/api/enrollment/cart/DEMO-LIFE").session(session).header("X-CSRF-Token", csrf))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(0));
    submit(q, "NONE").andExpect(status().isConflict());
    assertEmpty();
  }

  @Test
  void mainCannotBeReducedBelowSelectedRider() throws Exception {
    prepare();
    mvc.perform(
            put("/api/enrollment/cart")
                .session(session)
                .header("X-CSRF-Token", csrf)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"productCode\":\"DEMO-ACCIDENT\",\"sumAssured\":200000000,\"quantity\":1}"))
        .andExpect(status().isOk());
    mvc.perform(
            put("/api/enrollment/cart")
                .session(session)
                .header("X-CSRF-Token", csrf)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productCode\":\"DEMO-LIFE\",\"sumAssured\":100000000,\"quantity\":1}"))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.message")
                .value(org.hamcrest.Matchers.containsString("Điều chỉnh hoặc bỏ bổ trợ")));
    mvc.perform(get("/api/enrollment/cart").session(session))
        .andExpect(jsonPath("$[0].sumAssured").value(500000000));
  }

  @Test
  void oversizedDraftAndUnknownStageRejected() throws Exception {
    draft(Map.of("fullName", "a".repeat(161), "dataConsent", true))
        .andExpect(status().isBadRequest());
    stage("skip-to-commit", application()).andExpect(status().isBadRequest());
    assertEmpty();
  }

  @Test
  void consentRequiredForDraftAndRevocationClearsDraftAndQuote() throws Exception {
    draft(Map.of("fullName", "Nháp chưa đồng ý")).andExpect(status().isBadRequest());
    String q = prepare();
    mvc.perform(delete("/api/enrollment/draft").session(session).header("X-CSRF-Token", csrf))
        .andExpect(status().isNoContent());
    mvc.perform(get("/api/enrollment/draft").session(session)).andExpect(status().isNoContent());
    mvc.perform(get("/api/enrollment/quote").session(session)).andExpect(status().isNoContent());
    mvc.perform(get("/api/enrollment/cart").session(session))
        .andExpect(jsonPath("$.length()").value(2));
    submit(q, "NONE").andExpect(status().isConflict());
    assertEmpty();
  }
}
