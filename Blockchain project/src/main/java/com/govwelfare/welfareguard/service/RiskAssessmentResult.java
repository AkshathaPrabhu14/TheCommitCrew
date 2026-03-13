package com.govwelfare.welfareguard.service;

import java.util.List;

public record RiskAssessmentResult(int riskScore, List<String> signals, int predictedLeakageRisk) {
  public String signalsText() {
    if (signals == null || signals.isEmpty()) return "";
    return String.join("; ", signals);
  }
}

