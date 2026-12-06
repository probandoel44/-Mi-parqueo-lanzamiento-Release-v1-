package com.appmiparqueo.appmiparqueo.service;

import java.time.Duration;
import java.time.LocalDateTime;

public final class ReservaRules {
    private static final Duration MIN_DURATION = Duration.ofMinutes(1);
    private static final Duration MAX_DURATION = Duration.ofDays(30);

    private ReservaRules() {
    }

    public static boolean overlaps(LocalDateTime start, LocalDateTime end,
            LocalDateTime otherStart, LocalDateTime otherEnd) {
        return start.isBefore(otherEnd) && end.isAfter(otherStart);
    }

    public static void validatePeriod(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("La hora final debe ser posterior a la hora de inicio.");
        }
        Duration duration = Duration.between(start, end);
        if (duration.compareTo(MIN_DURATION) < 0) {
            throw new IllegalArgumentException("La reserva debe durar al menos 1 minuto.");
        }
        if (duration.compareTo(MAX_DURATION) > 0) {
            throw new IllegalArgumentException("La reserva no puede superar 30 días.");
        }
    }
}