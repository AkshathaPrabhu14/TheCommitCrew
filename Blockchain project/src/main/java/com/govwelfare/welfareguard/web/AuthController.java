package com.govwelfare.welfareguard.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {
  @GetMapping("/login")
  public String login(@RequestParam(defaultValue = "beneficiary") String role, Model model) {
    model.addAttribute("role", role);
    model.addAttribute("pageTitle", role.equals("admin") ? "Admin Login" : "Beneficiary Login");
    model.addAttribute("pageSubtitle", role.equals("admin") ? "Secure access for governance monitoring" : "Secure access for scheme application");
    return "login";
  }

  @GetMapping("/admin/login")
  public String adminLogin() {
    return "redirect:/login?role=admin";
  }

  @GetMapping("/beneficiary/login")
  public String beneficiaryLogin() {
    return "redirect:/login?role=beneficiary";
  }
}

