package com.hosobaohiem.web.enrollment;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditRepository extends JpaRepository<OrderAudit, Long> {
  long countByOrderCreatedBy(String actor);
}
