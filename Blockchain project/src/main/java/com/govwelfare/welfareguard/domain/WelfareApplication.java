package com.govwelfare.welfareguard.domain;

import com.govwelfare.welfareguard.domain.Enums.ApplicationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(
    name = "welfare_application",
    indexes = {
      @Index(name = "idx_app_status", columnList = "status"),
      @Index(name = "idx_app_created_at", columnList = "createdAt")
    })
public class WelfareApplication {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "beneficiary_id", nullable = false)
  private Beneficiary beneficiary;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "scheme_id", nullable = false)
  private Scheme scheme;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ApplicationStatus status = ApplicationStatus.SUBMITTED;

  @Column(nullable = false)
  private Instant createdAt = Instant.now();

  @Column(nullable = false)
  private boolean eligibilityPassed;

  @Column(length = 2000)
  private String eligibilityNotes;

  @Column(nullable = false)
  private Integer riskScore = 0;

  @Column(length = 2000)
  private String riskSignals;

  @Column(length = 2000)
  private String decisionNotes;

  public Long getId() {
    return id;
  }

  public Beneficiary getBeneficiary() {
    return beneficiary;
  }

  public void setBeneficiary(Beneficiary beneficiary) {
    this.beneficiary = beneficiary;
  }

  public Scheme getScheme() {
    return scheme;
  }

  public void setScheme(Scheme scheme) {
    this.scheme = scheme;
  }

  public ApplicationStatus getStatus() {
    return status;
  }

  public void setStatus(ApplicationStatus status) {
    this.status = status;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public boolean isEligibilityPassed() {
    return eligibilityPassed;
  }

  public void setEligibilityPassed(boolean eligibilityPassed) {
    this.eligibilityPassed = eligibilityPassed;
  }

  public String getEligibilityNotes() {
    return eligibilityNotes;
  }

  public void setEligibilityNotes(String eligibilityNotes) {
    this.eligibilityNotes = eligibilityNotes;
  }

  public Integer getRiskScore() {
    return riskScore;
  }

  public void setRiskScore(Integer riskScore) {
    this.riskScore = riskScore;
  }

  public String getRiskSignals() {
    return riskSignals;
  }

  public void setRiskSignals(String riskSignals) {
    this.riskSignals = riskSignals;
  }

  public String getDecisionNotes() {
    return decisionNotes;
  }

  public void setDecisionNotes(String decisionNotes) {
    this.decisionNotes = decisionNotes;
  }
}

