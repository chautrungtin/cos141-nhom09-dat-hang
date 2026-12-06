package com.hosobaohiem.web.enrollment;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<InsuranceOrder, Long> {
  java.util.Optional<InsuranceOrder> findByQuoteIdAndCreatedBy(String quoteId, String createdBy);

  java.util.Optional<InsuranceOrder> findByApplicationNumberAndCreatedBy(
      String number, String actor);

  java.util.List<InsuranceOrder> findTop30ByCreatedByOrderByIdDesc(String actor);

  long countByCreatedBy(String actor);
}
