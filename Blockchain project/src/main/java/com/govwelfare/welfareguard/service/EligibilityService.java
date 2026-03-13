package com.govwelfare.welfareguard.service;

import com.govwelfare.welfareguard.domain.Beneficiary;
import com.govwelfare.welfareguard.domain.Scheme;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class EligibilityService {
  public record EligibilityResult(boolean passed, List<String> reasons) {
    public String reasonsText() {
      if (reasons == null || reasons.isEmpty()) return "";
      return String.join("; ", reasons);
    }
  }

  public EligibilityResult check(Beneficiary b, Scheme s) {
    List<String> reasons = new ArrayList<>();
    boolean passed = true;

    if (b.getAge() < s.getMinAge() || b.getAge() > s.getMaxAge()) {
      passed = false;
      reasons.add("Age not within range (" + s.getMinAge() + "-" + s.getMaxAge() + ")");
    }
    if (b.getAnnualIncome().compareTo(s.getMaxAnnualIncome()) > 0) {
      passed = false;
      reasons.add("Income exceeds max (" + s.getMaxAnnualIncome() + ")");
    }

    return new EligibilityResult(passed, reasons);
  }
}

