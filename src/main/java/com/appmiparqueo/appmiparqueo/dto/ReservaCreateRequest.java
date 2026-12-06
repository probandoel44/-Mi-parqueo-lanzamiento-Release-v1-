package com.appmiparqueo.appmiparqueo.dto;

import java.time.LocalDateTime;
import javax.validation.constraints.NotNull;

public record ReservaCreateRequest(
        @NotNull Integer vehiculoId,
        @NotNull Integer puestoId,
        @NotNull LocalDateTime horaInicio,
        @NotNull LocalDateTime horaFin) {
}