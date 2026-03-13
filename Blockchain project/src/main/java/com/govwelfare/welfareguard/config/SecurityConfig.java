package com.govwelfare.welfareguard.config;

import java.io.IOException;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import com.govwelfare.welfareguard.domain.UserAccount;
import com.govwelfare.welfareguard.repo.UserAccountRepository;

import jakarta.servlet.http.HttpServletRequest;

@Configuration
public class SecurityConfig {

  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  UserDetailsService userDetailsService(UserAccountRepository userAccountRepository) {
    return username -> {
      UserAccount account =
          userAccountRepository
              .findByUsername(username)
              .orElseThrow(() -> new org.springframework.security.core.userdetails.UsernameNotFoundException("User not found"));
      return User.withUsername(account.getUsername())
          .password(account.getPasswordHash())
          .roles(account.getRole().name())
          .build();
    };
  }

  @Bean
  SecurityFilterChain appSecurity(HttpSecurity http) throws Exception {
    http
        .csrf(csrf -> csrf.disable())
        .authorizeHttpRequests(
            auth ->
                auth
                    .requestMatchers("/app.css", "/app.js", "/webjars/**").permitAll()
                    .requestMatchers("/admin/login", "/beneficiary/login", "/login", "/logout").permitAll()
                    .requestMatchers("/api/alerts/stream").hasRole("ADMIN")
                    .requestMatchers("/", "/schemes", "/applications", "/ledger", "/blockchain", "/admin/**").hasRole("ADMIN")
                    .requestMatchers("/beneficiaries", "/disbursements", "/apply")
                    .hasAnyRole("ADMIN", "BENEFICIARY")
                    .anyRequest()
                    .authenticated())
        .formLogin(
            form ->
                form.loginProcessingUrl("/login")
                    .loginPage("/beneficiary/login")
                    .successHandler(roleBasedSuccessHandler())
                    .failureHandler(loginFailureHandler())
                    .permitAll())
        .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/admin/login"))
        .httpBasic(Customizer.withDefaults());

    return http.build();
  }

  private AuthenticationSuccessHandler roleBasedSuccessHandler() {
    return (HttpServletRequest request,
        jakarta.servlet.http.HttpServletResponse response,
        Authentication authentication) -> {
      var roles = AuthorityUtils.authorityListToSet(authentication.getAuthorities());
      try {
        if (roles.contains("ROLE_ADMIN")) {
          response.sendRedirect("/");
        } else {
          response.sendRedirect("/apply");
        }
      } catch (IOException e) {
        throw new RuntimeException(e);
      }
    };
  }

  private AuthenticationFailureHandler loginFailureHandler() {
    return (HttpServletRequest request,
        jakarta.servlet.http.HttpServletResponse response,
        org.springframework.security.core.AuthenticationException exception) -> {
      String loginPage = request.getParameter("loginPage");
      if (loginPage == null || loginPage.isBlank()) {
        loginPage = "/beneficiary/login";
      }
      response.sendRedirect(loginPage + "?error");
    };
  }
}

