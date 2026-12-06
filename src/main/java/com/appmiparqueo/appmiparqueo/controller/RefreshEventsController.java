package com.appmiparqueo.appmiparqueo.controller;

import javax.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.appmiparqueo.appmiparqueo.service.DisponibilidadEventPublisher;

@RestController
public class RefreshEventsController {
    private final DisponibilidadEventPublisher eventPublisher;

    public RefreshEventsController(DisponibilidadEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @GetMapping(value = "/view/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> eventos(HttpSession session) {
        if (session == null || session.getAttribute("authenticatedUser") == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(eventPublisher.subscribe());
    }

    @GetMapping(value = "/api/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> eventosApi(HttpSession session) {
        if (session == null || session.getAttribute("authenticatedUser") == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(eventPublisher.subscribe());
    }
}
