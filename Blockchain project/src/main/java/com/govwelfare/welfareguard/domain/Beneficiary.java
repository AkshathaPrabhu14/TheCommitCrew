package com.govwelfare.welfareguard.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "beneficiary",
    indexes = {
      @Index(name = "idx_beneficiary_aadhaar", columnList = "aadhaar", unique = true),
      @Index(name = "idx_beneficiary_bank", columnList = "bankAccountHash")
    })
public class Beneficiary {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String fullName;

  @Column(nullable = false, length = 12, unique = true)
  private String aadhaar;

  @Column(nullable = false)
  private Integer age;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal annualIncome;

  @Column(nullable = false)
  private String district;

  @Column(nullable = false)
  private String phone;

  @Column(nullable = false)
  private String bankName;

  @Column(nullable = false)
  private String bankAccountLast4;

  @Column(nullable = false)
  private String bankAccountHash;

  @Column(nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public String getFullName() {
    return fullName;
  }

  public void setFullName(String fullName) {
    this.fullName = fullName;
  }

  public String getAadhaar() {
    return aadhaar;
  }

  public void setAadhaar(String aadhaar) {
    this.aadhaar = aadhaar;
  }

  public Integer getAge() {
    return age;
  }

  public void setAge(Integer age) {
    this.age = age;
  }

  public BigDecimal getAnnualIncome() {
    return annualIncome;
  }

  public void setAnnualIncome(BigDecimal annualIncome) {
    this.annualIncome = annualIncome;
  }

  public String getDistrict() {
    return district;
  }

  public void setDistrict(String district) {
    this.district = district;
  }

  public String getPhone() {
    return phone;
  }

  public void setPhone(String phone) {
    this.phone = phone;
  }

  public String getBankName() {
    return bankName;
  }

  public void setBankName(String bankName) {
    this.bankName = bankName;
  }

  public String getBankAccountLast4() {
    return bankAccountLast4;
  }

  public void setBankAccountLast4(String bankAccountLast4) {
    this.bankAccountLast4 = bankAccountLast4;
  }

  public String getBankAccountHash() {
    return bankAccountHash;
  }

  public void setBankAccountHash(String bankAccountHash) {
    this.bankAccountHash = bankAccountHash;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}

