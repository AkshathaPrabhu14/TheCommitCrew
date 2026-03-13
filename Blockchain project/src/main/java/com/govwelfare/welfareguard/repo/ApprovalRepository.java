package com.govwelfare.welfareguard.repo;

import com.govwelfare.welfareguard.domain.Approval;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApprovalRepository extends JpaRepository<Approval, Long> {
  long countByApplicationId(Long applicationId);

  boolean existsByApplicationIdAndAdminId(Long applicationId, Long adminId);
}

