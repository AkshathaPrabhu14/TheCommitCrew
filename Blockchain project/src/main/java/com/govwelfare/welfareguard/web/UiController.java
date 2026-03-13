package com.govwelfare.welfareguard.web;

import com.govwelfare.welfareguard.domain.Beneficiary;
import com.govwelfare.welfareguard.domain.Scheme;
import com.govwelfare.welfareguard.domain.WelfareApplication;
import com.govwelfare.welfareguard.repo.BeneficiaryRepository;
import com.govwelfare.welfareguard.repo.DisbursementRepository;
import com.govwelfare.welfareguard.repo.LedgerEntryRepository;
import com.govwelfare.welfareguard.repo.SchemeRepository;
import com.govwelfare.welfareguard.repo.WelfareApplicationRepository;
import com.govwelfare.welfareguard.service.ApplicationService;
import com.govwelfare.welfareguard.service.Hashing;
import com.govwelfare.welfareguard.service.UserAccountService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.Comparator;
import java.security.Principal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class UiController {
  private final BeneficiaryRepository beneficiaryRepository;
  private final SchemeRepository schemeRepository;
  private final WelfareApplicationRepository applicationRepository;
  private final DisbursementRepository disbursementRepository;
  private final LedgerEntryRepository ledgerEntryRepository;
  private final ApplicationService applicationService;
  private final UserAccountService userAccountService;

  public UiController(
      BeneficiaryRepository beneficiaryRepository,
      SchemeRepository schemeRepository,
      WelfareApplicationRepository applicationRepository,
      DisbursementRepository disbursementRepository,
      LedgerEntryRepository ledgerEntryRepository,
      ApplicationService applicationService,
      UserAccountService userAccountService) {
    this.beneficiaryRepository = beneficiaryRepository;
    this.schemeRepository = schemeRepository;
    this.applicationRepository = applicationRepository;
    this.disbursementRepository = disbursementRepository;
    this.ledgerEntryRepository = ledgerEntryRepository;
    this.applicationService = applicationService;
    this.userAccountService = userAccountService;
  }

  @ModelAttribute("currentRole")
  public String currentRole() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || auth.getAuthorities() == null) return null;
    boolean isAdmin =
        auth.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    boolean isBeneficiary =
        auth.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_BENEFICIARY"));
    if (isAdmin) return "ADMIN";
    if (isBeneficiary) return "BENEFICIARY";
    return null;
  }

  @GetMapping("/")
  public String dashboard(Model model) {
    model.addAttribute("beneficiaryCount", beneficiaryRepository.count());
    model.addAttribute("schemeCount", schemeRepository.count());
    model.addAttribute("applicationCount", applicationRepository.count());
    model.addAttribute("disbursementCount", disbursementRepository.count());
    model.addAttribute("recentApplications", applicationRepository.findTop25ByOrderByCreatedAtDesc());
    model.addAttribute("recentDisbursements", disbursementRepository.findTop25ByOrderByCreatedAtDesc());
    model.addAttribute("recentLedger", ledgerEntryRepository.findAll().stream()
        .sorted(Comparator.comparing((com.govwelfare.welfareguard.domain.LedgerEntry e) -> e.getId()).reversed())
        .limit(20)
        .toList());
    return "dashboard";
  }

  @GetMapping("/beneficiaries")
  public String beneficiaries(Model model) {
    model.addAttribute("beneficiaries", beneficiaryRepository.findAll().stream()
        .sorted(Comparator.comparing(Beneficiary::getCreatedAt).reversed()).toList());
    model.addAttribute("form", new BeneficiaryForm());
    return "beneficiaries";
  }

  @PostMapping("/beneficiaries")
  public String createBeneficiary(
      @Valid @ModelAttribute("form") BeneficiaryForm form,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes ra) {
    if (bindingResult.hasErrors()) {
      model.addAttribute("beneficiaries", beneficiaryRepository.findAll());
      return "beneficiaries";
    }
    String acct = form.getBankAccountNumber().trim();
    String last4 = acct.length() >= 4 ? acct.substring(acct.length() - 4) : acct;
    String hash = Hashing.sha256Hex(form.getBankName().trim() + "|" + acct);

    Beneficiary b = new Beneficiary();
    b.setFullName(form.getFullName().trim());
    b.setAadhaar(form.getAadhaar().trim());
    b.setAge(form.getAge());
    b.setAnnualIncome(form.getAnnualIncome());
    b.setDistrict(form.getDistrict().trim());
    b.setPhone(form.getPhone().trim());
    b.setBankName(form.getBankName().trim());
    b.setBankAccountLast4(last4);
    b.setBankAccountHash(hash);
    b = beneficiaryRepository.save(b);

    userAccountService.createBeneficiaryAccount(b, form.getLoginUsername().trim(), form.getLoginPassword());

    ra.addFlashAttribute("toast", "Beneficiary + login created: " + b.getFullName());
    return "redirect:/beneficiaries";
  }

  @GetMapping("/schemes")
  public String schemes(Model model) {
    model.addAttribute("schemes", schemeRepository.findAll().stream()
        .sorted(Comparator.comparing(Scheme::getCreatedAt).reversed()).toList());
    model.addAttribute("form", new SchemeForm());
    return "schemes";
  }

  @PostMapping("/schemes")
  public String createScheme(
      @Valid @ModelAttribute("form") SchemeForm form,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes ra) {
    if (bindingResult.hasErrors()) {
      model.addAttribute("schemes", schemeRepository.findAll());
      return "schemes";
    }
    Scheme s = new Scheme();
    s.setCode(form.getCode().trim().toUpperCase());
    s.setName(form.getName().trim());
    s.setDescription(form.getDescription().trim());
    s.setBenefitAmount(form.getBenefitAmount());
    s.setMinAge(form.getMinAge());
    s.setMaxAge(form.getMaxAge());
    s.setMaxAnnualIncome(form.getMaxAnnualIncome());
    schemeRepository.save(s);
    ra.addFlashAttribute("toast", "Scheme created: " + s.getCode());
    return "redirect:/schemes";
  }

  @GetMapping("/apply")
  public String apply(Model model) {
    model.addAttribute("beneficiaries", beneficiaryRepository.findAll());
    model.addAttribute("schemes", schemeRepository.findAll());
    model.addAttribute("form", new ApplyForm());
    return "apply";
  }

  @PostMapping("/apply")
  public String submitApplication(@Valid @ModelAttribute("form") ApplyForm form, BindingResult bindingResult, Model model, RedirectAttributes ra) {
    if (bindingResult.hasErrors()) {
      model.addAttribute("beneficiaries", beneficiaryRepository.findAll());
      model.addAttribute("schemes", schemeRepository.findAll());
      return "apply";
    }
    Beneficiary b = beneficiaryRepository.findById(form.getBeneficiaryId()).orElseThrow();
    Scheme s = schemeRepository.findById(form.getSchemeId()).orElseThrow();
    WelfareApplication app = applicationService.submit(b, s);
    ra.addFlashAttribute("toast", "Application submitted: #" + app.getId() + " (" + app.getStatus() + ")");
    String role = currentRole();
    if ("ADMIN".equals(role)) {
      return "redirect:/applications";
    }
    return "redirect:/disbursements";
  }

  @GetMapping("/applications")
  public String applications(Model model) {
    model.addAttribute("applications", applicationRepository.findTop25ByOrderByCreatedAtDesc());
    return "applications";
  }

  @PostMapping("/applications/approve")
  public String approveApplication(
      @RequestParam("id") Long applicationId,
      Principal principal,
      RedirectAttributes ra) {
    var admin =
        userAccountService
            .findByUsername(principal.getName())
            .orElseThrow();
    boolean created = applicationService.approveApplication(applicationId, admin);
    if (created) {
      ra.addFlashAttribute(
          "toast", "Approval recorded for application #" + applicationId + " by " + admin.getUsername());
    } else {
      ra.addFlashAttribute(
          "toast", "You have already approved application #" + applicationId);
    }
    return "redirect:/applications";
  }

  @GetMapping("/disbursements")
  public String disbursements(Model model) {
    model.addAttribute("disbursements", disbursementRepository.findTop25ByOrderByCreatedAtDesc());
    return "disbursements";
  }

  @GetMapping("/ledger")
  public String ledger(Model model, @RequestParam(name = "limit", defaultValue = "50") int limit) {
    int safeLimit = Math.min(Math.max(limit, 10), 200);
    model.addAttribute("entries", ledgerEntryRepository.findAll().stream()
        .sorted(Comparator.comparing((com.govwelfare.welfareguard.domain.LedgerEntry e) -> e.getId()).reversed())
        .limit(safeLimit)
        .toList());
    model.addAttribute("limit", safeLimit);
    return "ledger";
  }

  public static class BeneficiaryForm {
    @NotBlank private String fullName;
    @NotBlank private String aadhaar;
    @Min(0) @Max(120) private int age;
    @NotNull @DecimalMin("0.00") private BigDecimal annualIncome;
    @NotBlank private String district;
    @NotBlank private String phone;
    @NotBlank private String bankName;
    @NotBlank private String bankAccountNumber;
    @NotBlank private String loginUsername;
    @NotBlank private String loginPassword;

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

    public int getAge() {
      return age;
    }

    public void setAge(int age) {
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

    public String getBankAccountNumber() {
      return bankAccountNumber;
    }

    public void setBankAccountNumber(String bankAccountNumber) {
      this.bankAccountNumber = bankAccountNumber;
    }

    public String getLoginUsername() {
      return loginUsername;
    }

    public void setLoginUsername(String loginUsername) {
      this.loginUsername = loginUsername;
    }

    public String getLoginPassword() {
      return loginPassword;
    }

    public void setLoginPassword(String loginPassword) {
      this.loginPassword = loginPassword;
    }
  }

  public static class SchemeForm {
    @NotBlank private String code;
    @NotBlank private String name;
    @NotBlank private String description;
    @NotNull @DecimalMin("0.01") private BigDecimal benefitAmount;
    @Min(0) @Max(120) private int minAge;
    @Min(0) @Max(120) private int maxAge;
    @NotNull @DecimalMin("0.00") private BigDecimal maxAnnualIncome;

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

    public int getMinAge() {
      return minAge;
    }

    public void setMinAge(int minAge) {
      this.minAge = minAge;
    }

    public int getMaxAge() {
      return maxAge;
    }

    public void setMaxAge(int maxAge) {
      this.maxAge = maxAge;
    }

    public BigDecimal getMaxAnnualIncome() {
      return maxAnnualIncome;
    }

    public void setMaxAnnualIncome(BigDecimal maxAnnualIncome) {
      this.maxAnnualIncome = maxAnnualIncome;
    }
  }

  public static class ApplyForm {
    @NotNull private Long beneficiaryId;
    @NotNull private Long schemeId;

    public Long getBeneficiaryId() {
      return beneficiaryId;
    }

    public void setBeneficiaryId(Long beneficiaryId) {
      this.beneficiaryId = beneficiaryId;
    }

    public Long getSchemeId() {
      return schemeId;
    }

    public void setSchemeId(Long schemeId) {
      this.schemeId = schemeId;
    }
  }
}

