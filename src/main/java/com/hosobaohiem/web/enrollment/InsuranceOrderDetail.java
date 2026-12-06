package com.hosobaohiem.web.enrollment;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "nb_order_detail",
    uniqueConstraints = @UniqueConstraint(columnNames = {"order_id", "product_code"}))
public class InsuranceOrderDetail {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne(optional = false, fetch = FetchType.LAZY)
  @JoinColumn(name = "order_id", nullable = false)
  public InsuranceOrder order;

  @ManyToOne(optional = false, fetch = FetchType.LAZY)
  @JoinColumn(name = "product_code", nullable = false)
  public InsuranceProduct product;

  @Column(nullable = false, length = 160)
  public String productName;

  @Column(nullable = false, length = 12)
  public String kind;

  @Column(nullable = false)
  public int quantity;

  @Column(nullable = false, precision = 19, scale = 2)
  public BigDecimal sumAssured;

  @Column(nullable = false, precision = 19, scale = 2)
  public BigDecimal annualPremium;

  @Column(nullable = false, precision = 19, scale = 2)
  public BigDecimal installmentPremium;

  @Column(nullable = false, length = 40)
  public String tariffVersion;
}
