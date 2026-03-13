package com.govwelfare.welfareguard.repo;

import com.govwelfare.welfareguard.domain.Disbursement;
import com.govwelfare.welfareguard.domain.Enums.DisbursementStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

public interface DisbursementRepository extends JpaRepository<Disbursement, Long> {
  @EntityGraph(attributePaths = {"application", "application.beneficiary", "application.scheme"})
  List<Disbursement> findTop25ByOrderByCreatedAtDesc();

  @EntityGraph(attributePaths = {"application", "application.beneficiary", "application.scheme"})
  List<Disbursement> findByStatusOrderByCreatedAtDesc(DisbursementStatus status);

  @EntityGraph(attributePaths = {"application"})
  java.util.Optional<Disbursement> findTop1ByApplicationIdOrderByCreatedAtDesc(Long applicationId);
}

