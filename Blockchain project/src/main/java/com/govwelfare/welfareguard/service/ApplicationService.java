package com.govwelfare.welfareguard.service;

import com.govwelfare.welfareguard.domain.Approval;
import com.govwelfare.welfareguard.domain.Beneficiary;
import com.govwelfare.welfareguard.domain.Disbursement;
import com.govwelfare.welfareguard.domain.Enums.ApplicationStatus;
import com.govwelfare.welfareguard.domain.Enums.DisbursementStatus;
import com.govwelfare.welfareguard.domain.Enums.LedgerEventType;
import com.govwelfare.welfareguard.domain.Scheme;
import com.govwelfare.welfareguard.domain.WelfareApplication;
import com.govwelfare.welfareguard.domain.UserAccount;
import com.govwelfare.welfareguard.repo.ApprovalRepository;
import com.govwelfare.welfareguard.repo.DisbursementRepository;
import com.govwelfare.welfareguard.repo.WelfareApplicationRepository;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationService {
  private final WelfareApplicationRepository applicationRepository;
  private final DisbursementRepository disbursementRepository;
  private final EligibilityService eligibilityService;
  private final RiskEngineService riskEngineService;
  private final LedgerService ledgerService;
  private final AlertHub alertHub;
  private final ApprovalRepository approvalRepository;

  public ApplicationService(
      WelfareApplicationRepository applicationRepository,
      DisbursementRepository disbursementRepository,
      EligibilityService eligibilityService,
      RiskEngineService riskEngineService,
      LedgerService ledgerService,
      AlertHub alertHub,
      ApprovalRepository approvalRepository) {
    this.applicationRepository = applicationRepository;
    this.disbursementRepository = disbursementRepository;
    this.eligibilityService = eligibilityService;
    this.riskEngineService = riskEngineService;
    this.ledgerService = ledgerService;
    this.alertHub = alertHub;
    this.approvalRepository = approvalRepository;
  }

  @Transactional
  public WelfareApplication submit(Beneficiary beneficiary, Scheme scheme) {
    WelfareApplication app = new WelfareApplication();
    app.setBeneficiary(beneficiary);
    app.setScheme(scheme);
    app.setStatus(ApplicationStatus.SUBMITTED);
    app = applicationRepository.save(app);

    ledgerService.append(
        LedgerEventType.APPLICATION_SUBMITTED, "APPLICATION", app.getId(), Map.of("schemeCode", scheme.getCode()));

    EligibilityService.EligibilityResult elig = eligibilityService.check(beneficiary, scheme);
    app.setEligibilityPassed(elig.passed());
    app.setEligibilityNotes(elig.reasonsText());

    ledgerService.append(
        LedgerEventType.ELIGIBILITY_CHECKED,
        "APPLICATION",
        app.getId(),
        Map.of("passed", elig.passed(), "notes", elig.reasonsText()));

    if (!elig.passed()) {
      app.setStatus(ApplicationStatus.REJECTED);
      app.setDecisionNotes("Auto-rejected (eligibility failed)");
      applicationRepository.save(app);
      ledgerService.append(
          LedgerEventType.APPLICATION_REJECTED,
          "APPLICATION",
          app.getId(),
          Map.of("reason", "Eligibility failed", "notes", elig.reasonsText()));
      return app;
    }

    RiskAssessmentResult risk = riskEngineService.assess(app);
    app.setRiskScore(risk.riskScore());
    app.setRiskSignals(risk.signalsText());

    ledgerService.append(
        LedgerEventType.RISK_ASSESSED,
        "APPLICATION",
        app.getId(),
        Map.of("riskScore", risk.riskScore(), "predictedLeakageRisk", risk.predictedLeakageRisk(), "signals", app.getRiskSignals()));

    if (risk.riskScore() >= 70 || risk.predictedLeakageRisk() >= 75) {
      app.setStatus(ApplicationStatus.NEEDS_REVIEW);
      app.setDecisionNotes("Flagged for manual review (high risk)");
      alertHub.publish(
          "HIGH",
          "High-risk application flagged",
          "Application #" + app.getId() + " requires review (risk=" + risk.riskScore() + ", leakage=" + risk.predictedLeakageRisk() + ")",
          Map.of("applicationId", app.getId(), "riskScore", risk.riskScore(), "predictedLeakageRisk", risk.predictedLeakageRisk()));
    } else {
      app.setStatus(ApplicationStatus.APPROVED);
      app.setDecisionNotes("Auto-approved (low risk)");
      ledgerService.append(
          LedgerEventType.APPLICATION_APPROVED,
          "APPLICATION",
          app.getId(),
          Map.of("mode", "auto", "riskScore", risk.riskScore(), "predictedLeakageRisk", risk.predictedLeakageRisk()));
      initiateDisbursement(app);
    }

    return applicationRepository.save(app);
  }

  @Transactional
  public Disbursement initiateDisbursement(WelfareApplication app) {
    long approvals = approvalRepository.countByApplicationId(app.getId());
    if (approvals < 2 && app.getStatus() != ApplicationStatus.APPROVED) {
      throw new IllegalStateException("Cannot initiate disbursement: approval threshold not met (need at least 2 approvals)");
    }
    Disbursement d = new Disbursement();
    d.setApplication(app);
    d.setAmount(app.getScheme().getBenefitAmount());
    d.setStatus(DisbursementStatus.INITIATED);
    d.setTransferRef("TRX-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
    d = disbursementRepository.save(d);

    ledgerService.append(
        LedgerEventType.DISBURSEMENT_INITIATED,
        "DISBURSEMENT",
        d.getId(),
        Map.of("applicationId", app.getId(), "amount", d.getAmount(), "transferRef", d.getTransferRef()));

    // Simulated pipeline: send immediately; settle based on risk
    d.setStatus(DisbursementStatus.SENT);
    d.setSentAt(Instant.now());
    disbursementRepository.save(d);
    ledgerService.append(
        LedgerEventType.DISBURSEMENT_SENT,
        "DISBURSEMENT",
        d.getId(),
        Map.of("transferRef", d.getTransferRef()));

    boolean fail = app.getRiskScore() >= 80 && Math.random() < 0.35;
    if (fail) {
      d.setStatus(DisbursementStatus.FAILED);
      d.setFailureReason("Bank validation failed (simulated)");
      disbursementRepository.save(d);
      ledgerService.append(
          LedgerEventType.DISBURSEMENT_FAILED,
          "DISBURSEMENT",
          d.getId(),
          Map.of("reason", d.getFailureReason(), "riskScore", app.getRiskScore()));
      alertHub.publish(
          "MEDIUM",
          "Disbursement failed",
          "Transfer " + d.getTransferRef() + " failed for Application #" + app.getId(),
          Map.of("disbursementId", d.getId(), "applicationId", app.getId(), "transferRef", d.getTransferRef()));
      return d;
    }

    d.setStatus(DisbursementStatus.SETTLED);
    d.setSettledAt(Instant.now());
    disbursementRepository.save(d);
    ledgerService.append(
        LedgerEventType.DISBURSEMENT_SETTLED,
        "DISBURSEMENT",
        d.getId(),
        Map.of("transferRef", d.getTransferRef(), "settledAt", d.getSettledAt().toString()));
    return d;
  }

  @Transactional
  public boolean approveApplication(Long applicationId, UserAccount admin) {
    WelfareApplication app =
        applicationRepository.findById(applicationId).orElseThrow();

    if (approvalRepository.existsByApplicationIdAndAdminId(app.getId(), admin.getId())) {
      return false;
    }

    Approval approval = new Approval();
    approval.setApplication(app);
    approval.setAdmin(admin);
    approvalRepository.save(approval);

    ledgerService.append(
        LedgerEventType.APPLICATION_APPROVED,
        "APPLICATION",
        app.getId(),
        Map.of("mode", "consensus", "approvedBy", admin.getUsername()));

    long approvals = approvalRepository.countByApplicationId(app.getId());
    if (approvals >= 2) {
      boolean hasDisbursement =
          disbursementRepository
              .findTop1ByApplicationIdOrderByCreatedAtDesc(app.getId())
              .isPresent();
      if (!hasDisbursement && app.getStatus() == ApplicationStatus.NEEDS_REVIEW) {
        app.setStatus(ApplicationStatus.APPROVED);
        app.setDecisionNotes("Approved via multi-admin consensus");
        applicationRepository.save(app);
        initiateDisbursement(app);
      }
    }

    return true;
  }
}

