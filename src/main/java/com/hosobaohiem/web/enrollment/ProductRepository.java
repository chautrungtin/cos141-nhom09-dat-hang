package com.hosobaohiem.web.enrollment;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<InsuranceProduct, String> {
  java.util.List<InsuranceProduct> findAllByActiveTrueOrderByKindAscCodeAsc();
}
