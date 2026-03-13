package com.govwelfare.welfareguard.service;

import com.govwelfare.welfareguard.domain.Beneficiary;
import com.govwelfare.welfareguard.domain.Scheme;
import com.govwelfare.welfareguard.domain.WelfareApplication;
import com.govwelfare.welfareguard.repo.BeneficiaryRepository;
import com.govwelfare.welfareguard.repo.WelfareApplicationRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class RiskEngineService {
  private final BeneficiaryRepository beneficiaryRepository;
  private final WelfareApplicationRepository welfareApplicationRepository;

  public RiskEngineService(
      BeneficiaryRepository beneficiaryRepository, WelfareApplicationRepository welfareApplicationRepository) {
    this.beneficiaryRepository = beneficiaryRepository;
    this.welfareApplicationRepository = welfareApplicationRepository;
  }

  public RiskAssessmentResult assess(WelfareApplication application) {
    Beneficiary b = application.getBeneficiary();
    Scheme s = application.getScheme();

    List<String> signals = new ArrayList<>();
    int score = 0;

    // Signal: shared bank account hash across beneficiaries (high fraud risk)
    int sameBank = beneficiaryRepository.findByBankAccountHash(b.getBankAccountHash()).size();
    if (sameBank >= 2) {
      score += 45;
      signals.add("Shared bank account detected across " + sameBank + " beneficiaries");
    }

    // Signal: income close to threshold (boundary gaming)
    BigDecimal diff = s.getMaxAnnualIncome().subtract(b.getAnnualIncome());
    if (diff.signum() >= 0) {
      BigDecimal pct = diff.divide(s.getMaxAnnualIncome(), 4, RoundingMode.HALF_UP);
      if (pct.compareTo(new BigDecimal("0.03")) <= 0) {
        score += 12;
        signals.add("Income near eligibility cutoff");
      }
    }

    // Signal: very new beneficiary registration (identity risk)
    if (Duration.between(b.getCreatedAt(), Instant.now()).toHours() < 24) {
      score += 10;
      signals.add("Recently created beneficiary profile");
    }

    // Signal: district-based leakage prior (demo heuristic)
    String d = b.getDistrict().toLowerCase();
    if (d.contains("border") || d.contains("remote")) {
      score += 10;
      signals.add("Higher-leakage district profile");
    }

    // Signal: application timing anomaly (demo)
    Instant created = application.getCreatedAt();
    int hour = created.atZone(java.time.ZoneId.systemDefault()).getHour();
    if (hour <= 5) {
      score += 8;
      signals.add("Application submitted at unusual hours");
    }

    // Clamp
    score = Math.max(0, Math.min(100, score));

    // Predict leakage risk (0..100) as a function of risk + benefit size
    int benefitBoost =
        s.getBenefitAmount().compareTo(new BigDecimal("5000")) >= 0
            ? 10
            : (s.getBenefitAmount().compareTo(new BigDecimal("2000")) >= 0 ? 5 : 0);
    int predictedLeakageRisk = Math.max(0, Math.min(100, (int) Math.round(score * 0.75) + benefitBoost));

    return new RiskAssessmentResult(score, signals, predictedLeakageRisk);
  }
}

