package com.appmiparqueo.appmiparqueo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() {
    }

    public record SessionResponse(Integer id, String nombre, String apellido, String correo, Long rol) {
    }

    public record ProfileRequest(String nombre, String apellido) {
    }

    public record EspacioResponse(Integer id, String codigo, String zona, String nivel, String estado) {
    }

    public record VehiculoResponse(Integer id, String placa, String tipoVehiculo, String marca,
                                   String modelo, String color, String codigoQr, boolean activo) {
    }

    public record MovimientoResponse(Integer id, String placa, String tipoVehiculo, String usuarioCliente,
                                     String puestoCodigo, LocalDateTime ingreso, LocalDateTime salida,
                                     String metodoAcceso, String estado) {
    }

    public record PagoResponse(Integer id, String referencia, String reserva, String metodo,
                               BigDecimal valor, LocalDateTime fecha, String estado) {
    }

    public record AlertaResponse(Integer id, String titulo, String mensaje, String nivel,
                                 LocalDateTime fecha, boolean resuelta) {
    }

    public record ReservaNotificationResponse(Integer id, String titulo, String mensaje,
                                              LocalDateTime fecha) {
    }

    public record ClientDashboardResponse(ProfileResponse profile, int visitas, int puntos,
                                          int espaciosDisponibles, List<VehiculoResponse> vehiculos,
                                          List<ReservaResponse> reservas, List<MovimientoResponse> movimientos,
                                          List<PagoResponse> pagos,
                                          List<ReservaNotificationResponse> notificaciones) {
    }

    public record ProfileResponse(Integer id, String nombre, String apellido, String correo,
                                  String telefono, int visitas, int puntos) {
    }

    public record AdminDashboardResponse(long puestosDisponibles, long puestosReservados,
                                         long puestosOcupados, long ingresosActivos,
                                         long alertasPendientes, BigDecimal recaudo,
                                         List<MovimientoResponse> movimientos) {
    }

    public record OccupancyResponse(long totalPuestos, long puestosDisponibles, long puestosOcupados,
                                    long puestosReservados, double porcentajeOcupacion,
                                    List<EspacioResponse> puestos) {
    }

    public record MovimientosResponse(long ingresosActivos, long puestosDisponibles,
                                      List<MovimientoResponse> movimientos,
                                      List<ReservaResponse> reservas,
                                      List<ReservaResponse> reservasPendientes,
                                      List<ClientOptionResponse> clientes) {
    }

    public record ClientOptionResponse(Integer id, String nombre, String apellido, String correo) {
    }

    public record PagosResponse(BigDecimal recaudo, int transacciones, long pagosPendientes,
                                BigDecimal ticketPromedio, List<PagoResponse> pagos) {
    }

    public record AlertasResponse(long pendientes, List<AlertaResponse> pendientesLista,
                                  List<AlertaResponse> resueltas) {
    }

    public record LoyaltyMemberResponse(Integer id, String nombre, String apellido, String correo,
                                        Integer puntos, Integer visitas, String nivel) {
    }

    public record LoyaltyResponse(int miembrosActivos, int puntosTotales, int visitasTotales,
                                  List<LoyaltyMemberResponse> clientes) {
    }

    public record VehicleLocationResponse(String placa, String puestoCodigo, String zona,
                                          String nivel, LocalDateTime ingreso) {
    }

    public record MovementEntryRequest(String placa, String tipoVehiculo, String usuarioCliente) {
    }

    public record MovementExitRequest(String placa, String metodo) {
    }

    public record ReservationEntryRequest(Integer id) {
    }

    public record OccupancyUpdateRequest(String estado) {
    }

    public record AlertCreateRequest(String titulo, String mensaje, String nivel) {
    }

    public record PaymentUpdateRequest(String metodo) {
    }

    public record SimulatedAccessRequest(String lectura, String tipoLectura,
                                         String operacion, String metodoPago) {
    }

    public record SimulatedAccessResponse(String placa, String operacion, String estadoBarrera) {
    }
}
