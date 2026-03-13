package com.govwelfare.welfareguard.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "scheme")
public class Scheme {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true)
  private String code;

  @Column(nullable = false)
  private String name;

  @Column(nullable = false, length = 2000)
  private String description;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal benefitAmount;

  @Column(nullable = false)
  private Integer minAge;

  @Column(nullable = false)
  private Integer maxAge;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal maxAnnualIncome;

  @Column(nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public BigDecimal getBenefitAmount() {
    return benefitAmount;
  }

  public void setBenefitAmount(BigDecimal benefitAmount) {
    this.benefitAmount = benefitAmount;
  }

  public Integer getMinAge() {
    return minAge;
  }

  public void setMinAge(Integer minAge) {
    this.minAge = minAge;
  }

  public Integer getMaxAge() {
    return maxAge;
  }

  public void setMaxAge(Integer maxAge) {
    this.maxAge = maxAge;
  }

  public BigDecimal getMaxAnnualIncome() {
    return maxAnnualIncome;
  }

  public void setMaxAnnualIncome(BigDecimal maxAnnualIncome) {
    this.maxAnnualIncome = maxAnnualIncome;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}

