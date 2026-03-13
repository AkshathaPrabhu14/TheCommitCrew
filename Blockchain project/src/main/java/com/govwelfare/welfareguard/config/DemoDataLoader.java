package com.govwelfare.welfareguard.config;

import com.govwelfare.welfareguard.domain.Beneficiary;
import com.govwelfare.welfareguard.domain.Scheme;
import com.govwelfare.welfareguard.repo.BeneficiaryRepository;
import com.govwelfare.welfareguard.repo.SchemeRepository;
import com.govwelfare.welfareguard.service.ApplicationService;
import com.govwelfare.welfareguard.service.Hashing;
import com.govwelfare.welfareguard.service.UserAccountService;
import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.demo", name = "seed", havingValue = "true", matchIfMissing = true)
public class DemoDataLoader implements CommandLineRunner {
  private final BeneficiaryRepository beneficiaryRepository;
  private final SchemeRepository schemeRepository;
  private final ApplicationService applicationService;
  private final UserAccountService userAccountService;

  public DemoDataLoader(
      BeneficiaryRepository beneficiaryRepository,
      SchemeRepository schemeRepository,
      ApplicationService applicationService,
      UserAccountService userAccountService) {
    this.beneficiaryRepository = beneficiaryRepository;
    this.schemeRepository = schemeRepository;
    this.applicationService = applicationService;
    this.userAccountService = userAccountService;
  }

  @Override
  public void run(String... args) {
    if (beneficiaryRepository.count() > 0 || schemeRepository.count() > 0) return;

    Scheme edu = new Scheme();
    edu.setCode("EDU01");
    edu.setName("Student Support Grant");
    edu.setDescription("Tuition support for eligible low-income students.");
    edu.setBenefitAmount(new BigDecimal("5000.00"));
    edu.setMinAge(16);
    edu.setMaxAge(28);
    edu.setMaxAnnualIncome(new BigDecimal("250000.00"));
    edu = schemeRepository.save(edu);

    Scheme agri = new Scheme();
    agri.setCode("AGRI1");
    agri.setName("Farmer Input Subsidy");
    agri.setDescription("Seasonal subsidy for verified small farmers.");
    agri.setBenefitAmount(new BigDecimal("2000.00"));
    agri.setMinAge(18);
    agri.setMaxAge(65);
    agri.setMaxAnnualIncome(new BigDecimal("300000.00"));
    agri = schemeRepository.save(agri);

    String sharedBankAcct = "9000111122223333";
    Beneficiary b1 = beneficiary("Akshatha R", "123456789001", 22, "245000.00", "Remote Hills", "9000000001", "DemoBank", sharedBankAcct);
    Beneficiary b2 = beneficiary("Naveen K", "123456789002", 24, "120000.00", "Remote Hills", "9000000002", "DemoBank", sharedBankAcct);
    Beneficiary b3 = beneficiary("Sanjana P", "123456789003", 35, "310000.00", "Central City", "9000000003", "DemoBank", "8888777766665555");
    Beneficiary b4 = beneficiary("Rahul S", "123456789004", 19, "80000.00", "Border Town", "9000000004", "DemoBank", "7777666655554444");

    b1 = beneficiaryRepository.save(b1);
    b2 = beneficiaryRepository.save(b2);
    b3 = beneficiaryRepository.save(b3);
    b4 = beneficiaryRepository.save(b4);

    // Seed users: one admin + beneficiary logins tied to demo beneficiaries
    userAccountService.createAdminIfMissing("admin", "admin123");
    userAccountService.createBeneficiaryAccount(b1, "akshatha", "password1");
    userAccountService.createBeneficiaryAccount(b2, "naveen", "password2");
    userAccountService.createBeneficiaryAccount(b4, "rahul", "password3");

    applicationService.submit(b1, edu); // near cutoff + shared bank -> high risk
    applicationService.submit(b2, edu); // shared bank -> high risk
    applicationService.submit(b3, agri); // income too high -> rejected
    applicationService.submit(b4, agri); // should pass, moderate risk
  }

  private static Beneficiary beneficiary(
      String name,
      String aadhaar,
      int age,
      String income,
      String district,
      String phone,
      String bankName,
      String bankAccountNumber) {
    String last4 = bankAccountNumber.length() >= 4 ? bankAccountNumber.substring(bankAccountNumber.length() - 4) : bankAccountNumber;
    String hash = Hashing.sha256Hex(bankName + "|" + bankAccountNumber);

    Beneficiary b = new Beneficiary();
    b.setFullName(name);
    b.setAadhaar(aadhaar);
    b.setAge(age);
    b.setAnnualIncome(new BigDecimal(income));
    b.setDistrict(district);
    b.setPhone(phone);
    b.setBankName(bankName);
    b.setBankAccountLast4(last4);
    b.setBankAccountHash(hash);
    return b;
  }
}

