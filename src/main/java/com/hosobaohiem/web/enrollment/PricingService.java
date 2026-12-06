package com.hosobaohiem.web.enrollment;

import com.hosobaohiem.web.enrollment.EnrollmentModels.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PricingService {
  public static final String DISCLOSURE =
      "Biểu phí và điều kiện sản phẩm GIẢ ĐỊNH phục vụ seminar. Phí tạm tính, chưa gồm điều chỉnh"
          + " sau thẩm định; không phải chào bán sản phẩm bảo hiểm thực tế. Gửi yêu cầu không xác"
          + " nhận thu phí, phát hành hợp đồng hay hiệu lực bảo hiểm. Bảo hiểm tạm thời (nếu có)"
          + " phụ thuộc điều khoản và xác nhận của doanh nghiệp bảo hiểm, không được cấp bởi demo"
          + " này.";
  private final ProductRepository products;

  public PricingService(ProductRepository products) {
    this.products = products;
  }

  public void validateSelection(Selection s) {
    if (s == null || s.productCode() == null || s.productCode().length() > 40)
      throw EnrollmentException.invalid("Chọn sản phẩm hợp lệ.");
    if (s.quantity() == null || s.quantity() != 1)
      throw EnrollmentException.invalid(
          "Mỗi quyền lợi cho một người được bảo hiểm có số lượng bằng 1; điều chỉnh số tiền bảo"
              + " hiểm thay vì số lượng.");
    InsuranceProduct p =
        products
            .findById(s.productCode())
            .orElseThrow(() -> EnrollmentException.invalid("Sản phẩm không tồn tại."));
    if (!p.active) throw EnrollmentException.invalid("Sản phẩm đã ngừng tiếp nhận yêu cầu.");
    if (s.sumAssured() == null
        || s.sumAssured().scale() > 2
        || s.sumAssured().compareTo(p.minSumAssured) < 0
        || s.sumAssured().compareTo(p.maxSumAssured) > 0)
      throw EnrollmentException.invalid(
          "Số tiền bảo hiểm ngoài giới hạn minh họa của " + p.name + ".");
  }

  @Transactional(readOnly = true)
  public Quote calculate(Application a, List<Selection> selections) {
    validateApplication(a);
    List<InsuranceProduct> ps = validatePlan(a, selections);
    int age = Period.between(a.dateOfBirth(), today()).getYears();
    List<QuoteLine> lines = new ArrayList<>();
    for (int i = 0; i < ps.size(); i++) {
      InsuranceProduct p = ps.get(i);
      Selection s = selections.get(i);

      BigDecimal ageFactor =
          BigDecimal.ONE.add(
              BigDecimal.valueOf(Math.max(0, age - 30)).multiply(new BigDecimal("0.02")));
      BigDecimal annual =
          s.sumAssured()
              .multiply(p.ratePerThousand)
              .multiply(ageFactor)
              .divide(new BigDecimal("1000"), 0, RoundingMode.HALF_UP);
      BigDecimal installment =
          annual.divide(BigDecimal.valueOf(a.frequency().periods), 0, RoundingMode.HALF_UP);
      lines.add(
          new QuoteLine(
              p.code,
              p.name,
              p.kind,
              s.sumAssured().setScale(2),
              1,
              annual.setScale(2),
              installment.setScale(2),
              p.tariffVersion));
    }
    BigDecimal annual =
        lines.stream().map(QuoteLine::annualPremium).reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal installment =
        lines.stream().map(QuoteLine::installmentPremium).reduce(BigDecimal.ZERO, BigDecimal::add);
    return new Quote(
        UUID.randomUUID().toString(),
        Instant.now().plusSeconds(900),
        a,
        List.copyOf(lines),
        annual,
        installment,
        DISCLOSURE);
  }

  static LocalDate today() {
    return LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
  }

  private static void text(String s, int max, String label) {
    if (s == null || s.isBlank() || s.length() > max)
      throw EnrollmentException.invalid(label + " bắt buộc và tối đa " + max + " ký tự.");
  }

  public void validateProfile(Application a) {
    if (a == null) throw EnrollmentException.invalid("Thiếu tờ khai yêu cầu bảo hiểm.");
    if (!Boolean.TRUE.equals(a.dataConsent()))
      throw EnrollmentException.invalid(
          "Cần đồng ý xử lý dữ liệu trước khi lưu và tiếp tục kê khai.");
    if (!Boolean.TRUE.equals(a.selfInsured()))
      throw EnrollmentException.invalid(
          "Demo chỉ hỗ trợ bên mua là người được bảo hiểm thành niên. Hồ sơ mua cho người khác cần"
              + " quy trình riêng.");
    text(a.fullName(), 160, "Họ tên");
    text(a.occupation(), 160, "Nghề nghiệp");
    if (a.dateOfBirth() == null
        || a.dateOfBirth().isAfter(today())
        || Period.between(a.dateOfBirth(), today()).getYears() < 18)
      throw EnrollmentException.invalid(
          "Bên mua/người được bảo hiểm phải từ 18 tuổi trong phạm vi demo.");
    if (a.phone() == null || !a.phone().matches("0[0-9]{9}"))
      throw EnrollmentException.invalid(
          "Nhập số điện thoại Việt Nam gồm 10 chữ số bắt đầu bằng 0.");
    if (a.annualIncome() == null
        || a.annualIncome().signum() <= 0
        || a.annualIncome().compareTo(new BigDecimal("999999999999")) > 0
        || a.annualIncome().scale() > 2)
      throw EnrollmentException.invalid("Thu nhập năm phải dương và trong giới hạn dữ liệu.");
  }

  public List<InsuranceProduct> validatePlan(Application a, List<Selection> selections) {
    validateProfile(a);
    if (a.coverageYears() == null
        || a.coverageYears() < 5
        || a.coverageYears() > 30
        || a.paymentYears() == null
        || a.paymentYears() < 5
        || !a.paymentYears().equals(a.coverageYears()))
      throw EnrollmentException.invalid(
          "Thời hạn bảo hiểm 5–30 năm; demo chỉ hỗ trợ đóng phí đều trong toàn bộ thời hạn bảo hiểm"
              + " (thời hạn đóng phí bằng thời hạn bảo hiểm).");
    if (a.frequency() == null) throw EnrollmentException.invalid("Chọn định kỳ đóng phí.");
    if (selections == null || selections.isEmpty() || selections.size() > 10)
      throw EnrollmentException.invalid("Phương án cần một sản phẩm chính và các bổ trợ phù hợp.");
    Set<String> codes = new HashSet<>();
    List<InsuranceProduct> ps = new ArrayList<>();
    for (Selection s : selections) {
      validateSelection(s);
      if (!codes.add(s.productCode()))
        throw EnrollmentException.invalid("Không lặp lại cùng một quyền lợi.");
      ps.add(products.findById(s.productCode()).orElseThrow());
    }
    var mains = ps.stream().filter(p -> "MAIN".equals(p.kind)).toList();
    if (mains.size() != 1)
      throw EnrollmentException.invalid("Mỗi yêu cầu phải có đúng một sản phẩm chính.");
    InsuranceProduct main = mains.get(0);
    BigDecimal mainSum =
        selections.stream()
            .filter(s -> s.productCode().equals(main.code))
            .findFirst()
            .orElseThrow()
            .sumAssured();
    int age = Period.between(a.dateOfBirth(), today()).getYears();
    for (int i = 0; i < ps.size(); i++) {
      InsuranceProduct p = ps.get(i);
      Selection s = selections.get(i);
      if (age < p.minAge || age > p.maxAge || age + a.coverageYears() > p.maxMaturityAge)
        throw EnrollmentException.invalid(
            "Tuổi tham gia/tuổi kết thúc không phù hợp với điều kiện minh họa của " + p.name + ".");
      if ("RIDER".equals(p.kind)
          && (!main.code.equals(p.requiredMainCode) || s.sumAssured().compareTo(mainSum) > 0))
        throw EnrollmentException.invalid(
            "Bổ trợ phải đi cùng sản phẩm chính tương thích; số tiền bảo hiểm bổ trợ không vượt sản"
                + " phẩm chính trong cấu hình demo.");
    }
    return ps;
  }

  public void validateDeclaration(Application a) {
    validateProfile(a);
    if (!"YES".equals(a.healthAnswer()) && !"NO".equals(a.healthAnswer()))
      throw EnrollmentException.invalid("Phải trả lời câu hỏi sức khỏe.");
    if (a.healthDetails() != null && a.healthDetails().length() > 2000)
      throw EnrollmentException.invalid("Chi tiết sức khỏe tối đa 2000 ký tự.");
    if ("YES".equals(a.healthAnswer()))
      text(a.healthDetails(), 2000, "Chi tiết sức khỏe để chuyển thẩm định");
    if (a.beneficiaries() == null || a.beneficiaries().isEmpty() || a.beneficiaries().size() > 5)
      throw EnrollmentException.invalid("Kê khai từ 1 đến 5 người thụ hưởng trong phạm vi demo.");
    BigDecimal total = BigDecimal.ZERO;
    Set<String> people = new HashSet<>();
    for (Beneficiary b : a.beneficiaries()) {
      if (b == null) throw EnrollmentException.invalid("Thiếu thông tin người thụ hưởng.");
      text(b.fullName(), 160, "Tên người thụ hưởng");
      text(b.relationship(), 80, "Quan hệ với người được bảo hiểm");
      if (b.dateOfBirth() == null || b.dateOfBirth().isAfter(today()))
        throw EnrollmentException.invalid("Ngày sinh người thụ hưởng không hợp lệ.");
      if (b.fullName().strip().equalsIgnoreCase(a.fullName().strip())
          && b.dateOfBirth().equals(a.dateOfBirth()))
        throw EnrollmentException.invalid(
            "Người thụ hưởng tử vong không thể là chính người được bảo hiểm.");
      if (!people.add(b.fullName().strip().toLowerCase(Locale.ROOT) + b.dateOfBirth()))
        throw EnrollmentException.invalid("Người thụ hưởng bị lặp.");
      if (b.percentage() == null
          || b.percentage().scale() > 2
          || b.percentage().signum() <= 0
          || b.percentage().compareTo(new BigDecimal("100")) > 0)
        throw EnrollmentException.invalid("Tỷ lệ thụ hưởng phải lớn hơn 0 và không quá 100%.");
      total = total.add(b.percentage());
    }
    if (total.compareTo(new BigDecimal("100")) != 0)
      throw EnrollmentException.invalid("Tổng tỷ lệ thụ hưởng phải bằng 100%.");
  }

  private void validateConfirmations(Application a) {
    if (!Boolean.TRUE.equals(a.truthfulDeclaration())
        || !Boolean.TRUE.equals(a.termsAcknowledged())
        || !Boolean.TRUE.equals(a.dataConsent()))
      throw EnrollmentException.invalid(
          "Cần xác nhận kê khai trung thực, đã đọc điều kiện minh họa và đồng ý xử lý dữ liệu phục"
              + " vụ yêu cầu này.");
  }

  private void validateApplication(Application a) {
    validateDeclaration(a);
    validateConfirmations(a);
  }

  public void validateStep(String step, Application a, List<Selection> selections) {
    switch (step) {
      case "profile" -> validateProfile(a);
      case "plan" -> validatePlan(a, selections);
      case "declaration" -> validateDeclaration(a);
      case "review" -> {
        validateApplication(a);
        validatePlan(a, selections);
      }
      default -> throw EnrollmentException.invalid("Bước kê khai không hợp lệ.");
    }
  }

  public void validateCartUpdate(Selection selection, List<Selection> current) {
    InsuranceProduct p = products.findById(selection.productCode()).orElseThrow();
    if ("RIDER".equals(p.kind)) {
      Selection main =
          current.stream()
              .filter(s -> s.productCode().equals(p.requiredMainCode))
              .findFirst()
              .orElseThrow(
                  () ->
                      EnrollmentException.invalid(
                          "Hãy chọn sản phẩm chính tương thích trước khi thêm bổ trợ."));
      if (selection.sumAssured().compareTo(main.sumAssured()) > 0)
        throw EnrollmentException.invalid(
            "Số tiền bảo hiểm bổ trợ không được vượt sản phẩm chính trong demo.");
    } else {
      for (Selection s : current) {
        InsuranceProduct other = products.findById(s.productCode()).orElseThrow();
        if ("MAIN".equals(other.kind) && !s.productCode().equals(selection.productCode()))
          throw EnrollmentException.invalid(
              "Bỏ sản phẩm chính hiện tại trước khi chọn phương án khác.");
        if ("RIDER".equals(other.kind)
            && (!p.code.equals(other.requiredMainCode)
                || s.sumAssured().compareTo(selection.sumAssured()) > 0))
          throw EnrollmentException.invalid(
              "Điều chỉnh hoặc bỏ bổ trợ trước khi giảm mức bảo vệ chính.");
      }
    }
  }

  public void validateDraftBounds(Application a) {
    if (a == null || !Boolean.TRUE.equals(a.dataConsent()))
      throw EnrollmentException.invalid("Chưa có đồng ý xử lý dữ liệu để lưu bản nháp.");
    if (a == null || (a.beneficiaries() != null && a.beneficiaries().size() > 5))
      throw EnrollmentException.invalid("Bản nháp chỉ hỗ trợ tối đa 5 người thụ hưởng.");
    if ((a.fullName() != null && a.fullName().length() > 160)
        || (a.occupation() != null && a.occupation().length() > 160)
        || (a.phone() != null && a.phone().length() > 20)
        || (a.healthDetails() != null && a.healthDetails().length() > 2000))
      throw EnrollmentException.invalid("Nội dung bản nháp vượt giới hạn dữ liệu.");
    if (a.beneficiaries() != null)
      for (Beneficiary b : a.beneficiaries())
        if (b == null
            || (b.fullName() != null && b.fullName().length() > 160)
            || (b.relationship() != null && b.relationship().length() > 80))
          throw EnrollmentException.invalid("Thông tin người thụ hưởng vượt giới hạn dữ liệu.");
  }
}
