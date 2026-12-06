package com.hosobaohiem.web.enrollment;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
@Table(
    name = "nb_order",
    uniqueConstraints = {
      @UniqueConstraint(columnNames = "quote_id"),
      @UniqueConstraint(columnNames = "application_number")
    })
public class InsuranceOrder {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @Column(name = "quote_id", nullable = false, length = 36)
  public String quoteId;

  @Column(name = "application_number", nullable = false, length = 48)
  public String applicationNumber;

  @Column(nullable = false, length = 100)
  public String createdBy;

  @Column(nullable = false)
  public Instant submittedAt;

  @Column(nullable = false, length = 40)
  public String status;

  @Column(nullable = false, length = 40)
  public String paymentStatus;

  @Column(nullable = false, length = 160)
  public String fullName;

  @Column(nullable = false)
  public LocalDate dateOfBirth;

  @Column(nullable = false, length = 20)
  public String phone;

  @Column(nullable = false, length = 160)
  public String occupation;

  @Column(nullable = false, precision = 19, scale = 2)
  public BigDecimal annualIncome;

  @Column(nullable = false)
  public int coverageYears;

  @Column(nullable = false)
  public int paymentYears;

  @Column(nullable = false, length = 24)
  public String frequency;

  @Column(nullable = false, length = 3)
  public String healthAnswer;

  @Column(nullable = false, length = 2000)
  public String healthDetails;

  @Column(nullable = false, precision = 19, scale = 2)
  public BigDecimal annualPremium;

  @Column(nullable = false, precision = 19, scale = 2)
  public BigDecimal installmentPremium;

  @Column(nullable = false)
  public boolean truthfulDeclaration;

  @Column(nullable = false)
  public boolean termsAcknowledged;

  @Column(nullable = false)
  public boolean dataConsent;

  @Column(nullable = false, length = 40)
  public String consentVersion;
}
