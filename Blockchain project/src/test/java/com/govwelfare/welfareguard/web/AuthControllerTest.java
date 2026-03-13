package com.govwelfare.welfareguard.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.govwelfare.welfareguard.domain.UserAccount;
import com.govwelfare.welfareguard.repo.UserAccountRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private UserAccountRepository userAccountRepository;
  @Autowired private PasswordEncoder passwordEncoder;

  @BeforeEach
  void setUp() {
    userAccountRepository.deleteAll();

    UserAccount admin = new UserAccount();
    admin.setUsername("admin");
    admin.setPasswordHash(passwordEncoder.encode("admin123"));
    admin.setRole(UserAccount.Role.ADMIN);
    userAccountRepository.save(admin);

    UserAccount beneficiary = new UserAccount();
    beneficiary.setUsername("beneficiary");
    beneficiary.setPasswordHash(passwordEncoder.encode("pass1"));
    beneficiary.setRole(UserAccount.Role.BENEFICIARY);
    userAccountRepository.save(beneficiary);
  }

  @Test
  void invalidAdminLoginRedirectsBackToAdminLoginPage() throws Exception {
    mockMvc
        .perform(
            post("/login")
                .param("username", "wrong")
                .param("password", "wrong")
                .param("loginPage", "/admin/login")
                .with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/admin/login?error"));
  }

  @Test
  void invalidBeneficiaryLoginRedirectsBackToBeneficiaryLoginPage() throws Exception {
    mockMvc
        .perform(
            post("/login")
                .param("username", "wrong")
                .param("password", "wrong")
                .param("loginPage", "/beneficiary/login")
                .with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/beneficiary/login?error"));
  }

  @Test
  void successfulAdminLoginRedirectsToDashboard() throws Exception {
    mockMvc
        .perform(
            post("/login")
                .param("username", "admin")
                .param("password", "admin123")
                .param("loginPage", "/admin/login")
                .with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/"));
  }

  @Test
  void successfulBeneficiaryLoginRedirectsToApplyPage() throws Exception {
    mockMvc
        .perform(
            post("/login")
                .param("username", "beneficiary")
                .param("password", "pass1")
                .param("loginPage", "/beneficiary/login")
                .with(csrf()))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/apply"));
  }
}
