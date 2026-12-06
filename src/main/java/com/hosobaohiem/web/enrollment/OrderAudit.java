package com.hosobaohiem.web.enrollment;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "nb_order_audit")
public class OrderAudit {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne(optional = false, fetch = FetchType.LAZY)
  @JoinColumn(name = "order_id", nullable = false)
  public InsuranceOrder order;

  @Column(nullable = false, length = 100)
  public String actor;

  @Column(nullable = false, length = 40)
  public String event;

  @Column(nullable = false)
  public Instant occurredAt;
}
