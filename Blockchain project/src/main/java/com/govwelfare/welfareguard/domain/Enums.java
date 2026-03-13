package com.govwelfare.welfareguard.domain;

public final class Enums {
  private Enums() {}

  public enum ApplicationStatus {
    SUBMITTED,
    NEEDS_REVIEW,
    APPROVED,
    REJECTED
  }

  public enum DisbursementStatus {
    INITIATED,
    SENT,
    SETTLED,
    FAILED
  }

  public enum LedgerEventType {
    APPLICATION_SUBMITTED,
    ELIGIBILITY_CHECKED,
    RISK_ASSESSED,
    APPLICATION_APPROVED,
    APPLICATION_REJECTED,
    DISBURSEMENT_INITIATED,
    DISBURSEMENT_SENT,
    DISBURSEMENT_SETTLED,
    DISBURSEMENT_FAILED
  }
}

