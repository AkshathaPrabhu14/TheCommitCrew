package com.govwelfare.welfareguard.service;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Component
public class AlertHub {
  private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

  public SseEmitter connect() {
    SseEmitter emitter = new SseEmitter(0L);
    emitters.add(emitter);
    emitter.onCompletion(() -> emitters.remove(emitter));
    emitter.onTimeout(() -> emitters.remove(emitter));
    emitter.onError((ex) -> emitters.remove(emitter));
    return emitter;
  }

  public void publish(String severity, String title, String message, Map<String, Object> meta) {
    Map<String, Object> payload =
        Map.of(
            "ts",
            Instant.now().toString(),
            "severity",
            severity,
            "title",
            title,
            "message",
            message,
            "meta",
            meta == null ? Map.of() : meta);

    for (SseEmitter emitter : emitters) {
      try {
        emitter.send(SseEmitter.event().name("alert").data(payload));
      } catch (IOException e) {
        emitters.remove(emitter);
      }
    }
  }
}

