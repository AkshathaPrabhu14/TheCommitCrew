package com.govwelfare.welfareguard.domain;

import com.govwelfare.welfareguard.domain.Enums.DisbursementStatus;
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
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "disbursement",
    indexes = {
      @Index(name = "idx_disbursement_status", columnList = "status"),
      @Index(name = "idx_disbursement_created", columnList = "createdAt")
    })
public class Disbursement {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "application_id", nullable = false)
  private WelfareApplication application;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal amount;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private DisbursementStatus status = DisbursementStatus.INITIATED;

  @Column(nullable = false)
  private Instant createdAt = Instant.now();

  @Column
  private Instant sentAt;

  @Column
  private Instant settledAt;

  @Column(length = 2000)
  private String failureReason;

  @Column(nullable = false, unique = true)
  private String transferRef;

  public Long getId() {
    return id;
  }

  public WelfareApplication getApplication() {
    return application;
  }

  public void setApplication(WelfareApplication application) {
    this.application = application;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public void setAmount(BigDecimal amount) {
    this.amount = amount;
  }

  public DisbursementStatus getStatus() {
    return status;
  }

  public void setStatus(DisbursementStatus status) {
    this.status = status;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getSentAt() {
    return sentAt;
  }

  public void setSentAt(Instant sentAt) {
    this.sentAt = sentAt;
  }

  public Instant getSettledAt() {
    return settledAt;
  }

  public void setSettledAt(Instant settledAt) {
    this.settledAt = settledAt;
  }

  public String getFailureReason() {
    return failureReason;
  }

  public void setFailureReason(String failureReason) {
    this.failureReason = failureReason;
  }

  public String getTransferRef() {
    return transferRef;
  }

  public void setTransferRef(String transferRef) {
    this.transferRef = transferRef;
  }
}

