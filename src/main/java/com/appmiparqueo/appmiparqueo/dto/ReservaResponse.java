package com.appmiparqueo.appmiparqueo.dto;

import com.appmiparqueo.appmiparqueo.model.Reserva;
import java.time.LocalDateTime;

public record ReservaResponse(
        Integer id,
        String codigo,
        String estado,
        LocalDateTime horaInicio,
        LocalDateTime horaFinEstimada,
        VehiculoResumen vehiculo,
        EspacioResumen espacio) {

    public static ReservaResponse from(Reserva reserva) {
        return new ReservaResponse(
                reserva.getId(),
                reserva.getCodigo(),
                reserva.getEstado(),
                reserva.getHoraInicio(),
                reserva.getHoraFinEstimada(),
                reserva.getVehiculo() == null ? null : new VehiculoResumen(
                        reserva.getVehiculo().getId(),
                        reserva.getVehiculo().getPlaca(),
                        reserva.getVehiculo().getTipoVehiculo()),
                reserva.getEspacio() == null ? null : new EspacioResumen(
                        reserva.getEspacio().getId(),
                        reserva.getEspacio().getCodigo(),
                        reserva.getEspacio().getZona()));
    }

    public record VehiculoResumen(Integer id, String placa, String tipo) {
    }

    public record EspacioResumen(Integer id, String codigo, String zona) {
    }
}