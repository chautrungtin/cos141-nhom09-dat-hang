package com.hosobaohiem.web.enrollment;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DetailRepository extends JpaRepository<InsuranceOrderDetail, Long> {
  java.util.List<InsuranceOrderDetail> findByOrderIdOrderById(Long id);

  long countByOrderCreatedBy(String actor);
}
