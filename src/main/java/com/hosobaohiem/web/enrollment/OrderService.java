package com.hosobaohiem.web.enrollment;

import com.hosobaohiem.web.enrollment.EnrollmentModels.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
  private final OrderRepository orders;
  private final DetailRepository details;
  private final BeneficiaryRepository beneficiaries;
  private final AuditRepository audits;
  private final ProductRepository products;
  private final PricingService pricing;
  private final boolean failuresEnabled;

  public OrderService(
      OrderRepository orders,
      DetailRepository details,
      BeneficiaryRepository beneficiaries,
      AuditRepository audits,
      ProductRepository products,
      PricingService pricing,
      @Value("${enrollment.demo-failures-enabled:false}") boolean failuresEnabled) {
    this.orders = orders;
    this.details = details;
    this.beneficiaries = beneficiaries;
    this.audits = audits;
    this.products = products;
    this.pricing = pricing;
    this.failuresEnabled = failuresEnabled;
  }

  public boolean failuresEnabled() {
    return failuresEnabled;
  }

  @Transactional(readOnly = true)
  public Optional<Receipt> existing(String quoteId, String actor) {
    return orders.findByQuoteIdAndCreatedBy(quoteId, actor).map(this::receipt);
  }


  @Transactional(rollbackFor = Exception.class)
  public Receipt submit(Quote quote, String actor, FailurePoint failure) {
    var existing = orders.findByQuoteIdAndCreatedBy(quote.id(), actor);
    if (existing.isPresent()) return receipt(existing.get());
    if (failure != FailurePoint.NONE && !failuresEnabled)
      throw new EnrollmentException(
          HttpStatus.FORBIDDEN,
          "DEMO_DISABLED",
          "Chức năng gây lỗi chỉ được bật bằng profile seminar.");
    if (quote.expiresAt().isBefore(Instant.now()))
      throw EnrollmentException.conflict("Bản xác nhận phí đã hết hạn. Vui lòng tính lại.");
    var selections =
        quote.lines().stream().map(l -> new Selection(l.productCode(), l.sumAssured(), 1)).toList();
    Quote fresh = pricing.calculate(quote.application(), selections);
    if (!quote.lines().equals(fresh.lines())
        || quote.installmentPremium().compareTo(fresh.installmentPremium()) != 0)
      throw EnrollmentException.conflict(
          "Biểu phí/điều kiện đã thay đổi. Vui lòng xem và xác nhận lại phí.");
    Application a = quote.application();
    InsuranceOrder o = new InsuranceOrder();
    o.quoteId = quote.id();
    o.applicationNumber =
        "YC-"
            + LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).toString().replace("-", "")
            + "-"
            + UUID.randomUUID().toString();
    o.createdBy = actor;
    o.submittedAt = Instant.now();
    o.status = "SUBMITTED_PENDING_REVIEW";
    o.paymentStatus = "NOT_COLLECTED";
    o.fullName = a.fullName().strip();
    o.dateOfBirth = a.dateOfBirth();
    o.phone = a.phone();
    o.occupation = a.occupation().strip();
    o.annualIncome = a.annualIncome();
    o.coverageYears = a.coverageYears();
    o.paymentYears = a.paymentYears();
    o.frequency = a.frequency().name();
    o.healthAnswer = a.healthAnswer();
    o.healthDetails = a.healthDetails() == null ? "" : a.healthDetails();
    o.annualPremium = fresh.annualPremium();
    o.installmentPremium = fresh.installmentPremium();
    o.truthfulDeclaration = true;
    o.termsAcknowledged = true;
    o.dataConsent = true;
    o.consentVersion = "SEMINAR-CONSENT-V1";
    orders.saveAndFlush(o);
    fail(failure, FailurePoint.AFTER_HEADER);
    for (QuoteLine l : fresh.lines()) {
      InsuranceOrderDetail d = new InsuranceOrderDetail();
      d.order = o;
      d.product = products.getReferenceById(l.productCode());
      d.productName = l.productName();
      d.kind = l.kind();
      d.quantity = 1;
      d.sumAssured = l.sumAssured();
      d.annualPremium = l.annualPremium();
      d.installmentPremium = l.installmentPremium();
      d.tariffVersion = l.tariffVersion();
      details.saveAndFlush(d);
      fail(failure, FailurePoint.AFTER_FIRST_DETAIL);
    }
    for (Beneficiary b : a.beneficiaries()) {
      OrderBeneficiary entity = new OrderBeneficiary();
      entity.order = o;
      entity.fullName = b.fullName().strip();
      entity.dateOfBirth = b.dateOfBirth();
      entity.relationship = b.relationship().strip();
      entity.percentage = b.percentage();
      beneficiaries.saveAndFlush(entity);
    }
    OrderAudit audit = new OrderAudit();
    audit.order = o;
    audit.actor = actor;
    audit.event = "SUBMITTED_PENDING_REVIEW";
    audit.occurredAt = Instant.now();
    audits.saveAndFlush(audit);
    return receipt(o);
  }

  private void fail(FailurePoint requested, FailurePoint point) {
    if (requested == point)
      throw new EnrollmentException(
          HttpStatus.CONFLICT,
          "DEMO_ROLLBACK",
          "Lỗi demo sau khi ghi "
              + (point == FailurePoint.AFTER_HEADER
                  ? "đầu yêu cầu"
                  : "đầu yêu cầu và chi tiết đầu tiên")
              + ". Giao dịch đã rollback; phương án trong phiên vẫn được giữ để thử lại.");
  }

  private Receipt receipt(InsuranceOrder o) {
    return new Receipt(
        o.applicationNumber,
        o.status,
        o.paymentStatus,
        o.installmentPremium,
        "Đã ghi nhận yêu cầu, chờ thẩm định. Chưa thu phí; chưa phát hành hợp đồng hoặc xác nhận"
            + " hiệu lực bảo hiểm.");
  }

  @Transactional(readOnly = true)
  public List<Receipt> list(String actor) {
    return orders.findTop30ByCreatedByOrderByIdDesc(actor).stream().map(this::receipt).toList();
  }

  @Transactional(readOnly = true)
  public Map<String, Object> detail(String number, String actor) {
    InsuranceOrder o =
        orders
            .findByApplicationNumberAndCreatedBy(number, actor)
            .orElseThrow(
                () ->
                    new EnrollmentException(
                        HttpStatus.NOT_FOUND,
                        "NOT_FOUND",
                        "Không tìm thấy yêu cầu thuộc tài khoản này."));
    var lines =
        details.findByOrderIdOrderById(o.id).stream()
            .map(
                d ->
                    new QuoteLine(
                        d.product.getCode(),
                        d.productName,
                        d.kind,
                        d.sumAssured,
                        d.quantity,
                        d.annualPremium,
                        d.installmentPremium,
                        d.tariffVersion))
            .toList();
    var bs =
        beneficiaries.findByOrderIdOrderById(o.id).stream()
            .map(b -> new Beneficiary(b.fullName, b.dateOfBirth, b.relationship, b.percentage))
            .toList();
    return Map.of(
        "receipt",
        receipt(o),
        "submittedAt",
        o.submittedAt,
        "fullName",
        o.fullName,
        "frequency",
        o.frequency,
        "annualPremium",
        o.annualPremium,
        "lines",
        lines,
        "beneficiaries",
        bs,
        "healthReview",
        "YES".equals(o.healthAnswer)
            ? "Cần thẩm định chi tiết sức khỏe"
            : "Chờ thẩm định hồ sơ; chưa chấp thuận bảo hiểm");
  }

  @Transactional(readOnly = true)
  public Map<String, Long> counts(String actor) {
    return Map.of(
        "orders",
        orders.countByCreatedBy(actor),
        "details",
        details.countByOrderCreatedBy(actor),
        "beneficiaries",
        beneficiaries.countByOrderCreatedBy(actor),
        "audits",
        audits.countByOrderCreatedBy(actor));
  }
}
