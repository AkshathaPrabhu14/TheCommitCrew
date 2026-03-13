package com.govwelfare.welfareguard.service;

import com.govwelfare.welfareguard.domain.Beneficiary;
import com.govwelfare.welfareguard.domain.UserAccount;
import com.govwelfare.welfareguard.repo.UserAccountRepository;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserAccountService {
  private final UserAccountRepository userAccountRepository;
  private final PasswordEncoder passwordEncoder;

  public UserAccountService(UserAccountRepository userAccountRepository, PasswordEncoder passwordEncoder) {
    this.userAccountRepository = userAccountRepository;
    this.passwordEncoder = passwordEncoder;
  }

  public Optional<UserAccount> findByUsername(String username) {
    return userAccountRepository.findByUsername(username);
  }

  @Transactional
  public UserAccount createAdminIfMissing(String username, String rawPassword) {
    return userAccountRepository
        .findByUsername(username)
        .orElseGet(
            () -> {
              UserAccount admin = new UserAccount();
              admin.setUsername(username);
              admin.setPasswordHash(passwordEncoder.encode(rawPassword));
              admin.setRole(UserAccount.Role.ADMIN);
              return userAccountRepository.save(admin);
            });
  }

  @Transactional
  public UserAccount createBeneficiaryAccount(Beneficiary beneficiary, String username, String rawPassword) {
    UserAccount account = new UserAccount();
    account.setUsername(username);
    account.setPasswordHash(passwordEncoder.encode(rawPassword));
    account.setRole(UserAccount.Role.BENEFICIARY);
    account.setBeneficiary(beneficiary);
    return userAccountRepository.save(account);
  }
}

