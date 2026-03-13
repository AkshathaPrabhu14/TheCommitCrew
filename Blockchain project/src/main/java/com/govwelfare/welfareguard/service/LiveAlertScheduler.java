package com.govwelfare.welfareguard.service;

import com.govwelfare.welfareguard.domain.Enums.ApplicationStatus;
import com.govwelfare.welfareguard.repo.WelfareApplicationRepository;
import java.util.Map;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class LiveAlertScheduler {
  private final AlertHub alertHub;
  private final WelfareApplicationRepository welfareApplicationRepository;

  public LiveAlertScheduler(AlertHub alertHub, WelfareApplicationRepository welfareApplicationRepository) {
    this.alertHub = alertHub;
    this.welfareApplicationRepository = welfareApplicationRepository;
  }

  @Scheduled(fixedDelay = 20000)
  public void heartbeat() {
    long needsReview = welfareApplicationRepository.findByStatusOrderByCreatedAtDesc(ApplicationStatus.NEEDS_REVIEW).size();
    if (needsReview > 0) {
      alertHub.publish(
          "HIGH",
          "Manual review backlog",
          needsReview + " application(s) are waiting for review",
          Map.of("needsReviewCount", needsReview));
      return;
    }

    alertHub.publish(
        "LOW",
        "Monitoring active",
        "Risk monitoring + ledger tracking are running",
        Map.of("scope", "system"));
  }
}

