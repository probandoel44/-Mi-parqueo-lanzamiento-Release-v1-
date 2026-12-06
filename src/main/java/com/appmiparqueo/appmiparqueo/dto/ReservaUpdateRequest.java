package com.appmiparqueo.appmiparqueo.dto;

import java.time.LocalDateTime;
import javax.validation.constraints.NotNull;

public record ReservaUpdateRequest(@NotNull LocalDateTime horaFin) {
}