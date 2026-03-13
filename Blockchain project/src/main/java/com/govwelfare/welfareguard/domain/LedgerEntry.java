package com.govwelfare.welfareguard.domain;

import com.govwelfare.welfareguard.domain.Enums.LedgerEventType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(
    name = "ledger_entry",
    indexes = {
      @Index(name = "idx_ledger_created_at", columnList = "createdAt"),
      @Index(name = "idx_ledger_event_type", columnList = "eventType"),
      @Index(name = "idx_ledger_subject", columnList = "subjectType,subjectId")
    })
public class LedgerEntry {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private LedgerEventType eventType;

  @Column(nullable = false)
  private Instant createdAt = Instant.now();

  @Column(nullable = false)
  private String subjectType;

  @Column(nullable = false)
  private Long subjectId;

  @Column(nullable = false, length = 4000)
  private String detailsJson;

  @Column(nullable = false)
  private String prevHash;

  @Column(nullable = false)
  private String hash;

  // Optional block metadata for upgraded blockchain features
  private Long blockNumber;

  @Column(length = 128)
  private String merkleRoot;

  // Optional digital signature metadata
  @Column(length = 512)
  private String signature;

  @Column(length = 512)
  private String signerPublicKey;

  public Long getId() {
    return id;
  }

  public LedgerEventType getEventType() {
    return eventType;
  }

  public void setEventType(LedgerEventType eventType) {
    this.eventType = eventType;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public String getSubjectType() {
    return subjectType;
  }

  public void setSubjectType(String subjectType) {
    this.subjectType = subjectType;
  }

  public Long getSubjectId() {
    return subjectId;
  }

  public void setSubjectId(Long subjectId) {
    this.subjectId = subjectId;
  }

  public String getDetailsJson() {
    return detailsJson;
  }

  public void setDetailsJson(String detailsJson) {
    this.detailsJson = detailsJson;
  }

  public String getPrevHash() {
    return prevHash;
  }

  public void setPrevHash(String prevHash) {
    this.prevHash = prevHash;
  }

  public String getHash() {
    return hash;
  }

  public void setHash(String hash) {
    this.hash = hash;
  }

  public Long getBlockNumber() {
    return blockNumber;
  }

  public void setBlockNumber(Long blockNumber) {
    this.blockNumber = blockNumber;
  }

  public String getMerkleRoot() {
    return merkleRoot;
  }

  public void setMerkleRoot(String merkleRoot) {
    this.merkleRoot = merkleRoot;
  }

  public String getSignature() {
    return signature;
  }

  public void setSignature(String signature) {
    this.signature = signature;
  }

  public String getSignerPublicKey() {
    return signerPublicKey;
  }

  public void setSignerPublicKey(String signerPublicKey) {
    this.signerPublicKey = signerPublicKey;
  }
}

