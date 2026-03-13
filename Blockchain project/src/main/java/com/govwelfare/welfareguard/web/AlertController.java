package com.govwelfare.welfareguard.web;

import com.govwelfare.welfareguard.service.AlertHub;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
public class AlertController {
  private final AlertHub alertHub;

  public AlertController(AlertHub alertHub) {
    this.alertHub = alertHub;
  }

  @GetMapping("/api/alerts/stream")
  public SseEmitter stream() {
    return alertHub.connect();
  }
}

