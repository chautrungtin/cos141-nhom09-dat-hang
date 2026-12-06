package com.hosobaohiem.web.enrollment;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class EnrollmentModels {
  private EnrollmentModels() {}

  public enum Frequency {
    ANNUAL(1),
    HALF_YEARLY(2),
    QUARTERLY(4),
    MONTHLY(12);
    public final int periods;

    Frequency(int n) {
      periods = n;
    }
  }

  public enum FailurePoint {
    NONE,
    AFTER_HEADER,
    AFTER_FIRST_DETAIL
  }

  @JsonIgnoreProperties(ignoreUnknown = false)
  public record Selection(String productCode, BigDecimal sumAssured, Integer quantity) {}

  public record Beneficiary(
      String fullName, LocalDate dateOfBirth, String relationship, BigDecimal percentage) {}

  @JsonIgnoreProperties(ignoreUnknown = false)
  public record Application(
      String fullName,
      LocalDate dateOfBirth,
      String phone,
      String occupation,
      BigDecimal annualIncome,
      Integer coverageYears,
      Integer paymentYears,
      Frequency frequency,
      Boolean selfInsured,
      String healthAnswer,
      String healthDetails,
      List<Beneficiary> beneficiaries,
      Boolean truthfulDeclaration,
      Boolean termsAcknowledged,
      Boolean dataConsent) {
    public Application {
      if (beneficiaries != null) beneficiaries = List.copyOf(beneficiaries);
    }
  }

  public record QuoteLine(
      String productCode,
      String productName,
      String kind,
      BigDecimal sumAssured,
      int quantity,
      BigDecimal annualPremium,
      BigDecimal installmentPremium,
      String tariffVersion) {}

  public record Quote(
      String id,
      Instant expiresAt,
      Application application,
      List<QuoteLine> lines,
      BigDecimal annualPremium,
      BigDecimal installmentPremium,
      String disclosure) {}

  public record Submit(String quoteId, FailurePoint failurePoint) {}

  public record Receipt(
      String applicationNumber,
      String status,
      String paymentStatus,
      BigDecimal installmentPremium,
      String message) {}
}
