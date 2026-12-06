package com.hosobaohiem.web.enrollment;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BeneficiaryRepository extends JpaRepository<OrderBeneficiary, Long> {
  java.util.List<OrderBeneficiary> findByOrderIdOrderById(Long id);

  long countByOrderCreatedBy(String actor);
}
