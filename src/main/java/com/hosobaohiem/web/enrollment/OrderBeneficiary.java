package com.hosobaohiem.web.enrollment;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "nb_beneficiary")
public class OrderBeneficiary {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne(optional = false, fetch = FetchType.LAZY)
  @JoinColumn(name = "order_id", nullable = false)
  public InsuranceOrder order;

  @Column(nullable = false, length = 160)
  public String fullName;

  @Column(nullable = false)
  public LocalDate dateOfBirth;

  @Column(nullable = false, length = 80)
  public String relationship;

  @Column(nullable = false, precision = 5, scale = 2)
  public BigDecimal percentage;
}
