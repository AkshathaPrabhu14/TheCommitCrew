package com.govwelfare.welfareguard.repo;

import com.govwelfare.welfareguard.domain.Enums.ApplicationStatus;
import com.govwelfare.welfareguard.domain.WelfareApplication;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

public interface WelfareApplicationRepository extends JpaRepository<WelfareApplication, Long> {
  @EntityGraph(attributePaths = {"beneficiary", "scheme"})
  List<WelfareApplication> findTop25ByOrderByCreatedAtDesc();

  @EntityGraph(attributePaths = {"beneficiary", "scheme"})
  List<WelfareApplication> findByStatusOrderByCreatedAtDesc(ApplicationStatus status);
}

