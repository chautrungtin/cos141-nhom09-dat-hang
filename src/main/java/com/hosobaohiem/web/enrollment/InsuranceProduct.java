package com.hosobaohiem.web.enrollment;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "nb_product")
public class InsuranceProduct {
  public String getCode() {
    return code;
  }

  @Id
  @Column(length = 40)
  public String code;

  @Column(nullable = false, length = 160)
  public String name;

  @Column(nullable = false, length = 12)
  public String kind;

  @Column(length = 40)
  public String requiredMainCode;

  @Column(nullable = false)
  public boolean active;

  @Column(nullable = false, precision = 19, scale = 2)
  public BigDecimal minSumAssured;

  @Column(nullable = false, precision = 19, scale = 2)
  public BigDecimal maxSumAssured;

  @Column(nullable = false, precision = 10, scale = 6)
  public BigDecimal ratePerThousand;

  @Column(nullable = false)
  public int minAge;

  @Column(nullable = false)
  public int maxAge;

  @Column(nullable = false)
  public int maxMaturityAge;

  @Column(nullable = false, length = 40)
  public String tariffVersion;
}
