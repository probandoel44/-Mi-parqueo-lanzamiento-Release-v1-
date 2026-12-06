package com.appmiparqueo.appmiparqueo.controller;

import com.appmiparqueo.appmiparqueo.dto.ApiDtos;
import com.appmiparqueo.appmiparqueo.dto.ReservaResponse;
import com.appmiparqueo.appmiparqueo.model.Alerta;
import com.appmiparqueo.appmiparqueo.model.Movimiento;
import com.appmiparqueo.appmiparqueo.model.Pago;
import com.appmiparqueo.appmiparqueo.model.Puesto;
import com.appmiparqueo.appmiparqueo.model.Usuarios;
import com.appmiparqueo.appmiparqueo.repository.AlertaRepository;
import com.appmiparqueo.appmiparqueo.repository.FidelizacionRepository;
import com.appmiparqueo.appmiparqueo.repository.MovimientoRepository;
import com.appmiparqueo.appmiparqueo.repository.PagoRepository;
import com.appmiparqueo.appmiparqueo.repository.PuestoRepository;
import com.appmiparqueo.appmiparqueo.repository.ReservaRepository;
import com.appmiparqueo.appmiparqueo.repository.UsuariosRepository;
import com.appmiparqueo.appmiparqueo.repository.VehiculoRepository;
import com.appmiparqueo.appmiparqueo.service.ParqueaderoService;
import com.appmiparqueo.appmiparqueo.service.SimuladorAccesoService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import javax.servlet.http.HttpSession;
import javax.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin")
public class AdminApiController {
    private static final List<String> ALERT_TYPES = Arrays.asList("INFO", "ADVERTENCIA", "CRITICA");

    private final PuestoRepository puestoRepository;
    private final MovimientoRepository movimientoRepository;
    private final PagoRepository pagoRepository;
    private final AlertaRepository alertaRepository;
    private final ReservaRepository reservaRepository;
    private final UsuariosRepository usuariosRepository;
    private final VehiculoRepository vehiculoRepository;
    private final FidelizacionRepository fidelizacionRepository;
    private final ParqueaderoService parqueaderoService;
    private final SimuladorAccesoService simuladorAccesoService;
    private final String adminEmail;

    public AdminApiController(PuestoRepository puestoRepository, MovimientoRepository movimientoRepository,
                              PagoRepository pagoRepository, AlertaRepository alertaRepository,
                              ReservaRepository reservaRepository, UsuariosRepository usuariosRepository,
                              VehiculoRepository vehiculoRepository, FidelizacionRepository fidelizacionRepository,
                              ParqueaderoService parqueaderoService, SimuladorAccesoService simuladorAccesoService,
                              @Value("${app.admin.email}") String adminEmail) {
        this.puestoRepository = puestoRepository;
        this.movimientoRepository = movimientoRepository;
        this.pagoRepository = pagoRepository;
        this.alertaRepository = alertaRepository;
        this.reservaRepository = reservaRepository;
        this.usuariosRepository = usuariosRepository;
        this.vehiculoRepository = vehiculoRepository;
        this.fidelizacionRepository = fidelizacionRepository;
        this.parqueaderoService = parqueaderoService;
        this.simuladorAccesoService = simuladorAccesoService;
        this.adminEmail = adminEmail;
    }

    @GetMapping("/dashboard")
    public ApiDtos.AdminDashboardResponse dashboard(HttpSession session) {
        ensureAdmin(session);
        parqueaderoService.expirarReservas(LocalDateTime.now());
        var topPayments = pagoRepository.findTop100ByOrderByIdDesc();
        BigDecimal collected = topPayments.stream()
                .filter(p -> "pagado".equalsIgnoreCase(p.getEstadoPago()))
                .map(Pago::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
        var movements = movimientoRepository.findTop100ByOrderByFechaIngresoDesc().stream()
                .limit(10).map(AdminApiController::movementDto).toList();
        return new ApiDtos.AdminDashboardResponse(puestoRepository.countByEstado("disponible"),
                puestoRepository.countByEstado("reservado"), puestoRepository.countByEstado("ocupado"),
                movimientoRepository.countByFechaSalidaIsNull(),
                alertaRepository.countByResueltaFalseAndNivelIn(ALERT_TYPES), collected, movements);
    }

    @GetMapping("/ocupacion")
    public ApiDtos.OccupancyResponse occupancy(HttpSession session) {
        ensureAdmin(session);
        parqueaderoService.expirarReservas(LocalDateTime.now());
        var puestos = puestoRepository.findAllByOrderByCodigoAsc();
        long available = puestoRepository.countByEstado("disponible");
        long occupied = puestoRepository.countByEstado("ocupado");
        long reserved = puestoRepository.countByEstado("reservado");
        double percent = puestos.isEmpty() ? 0 : occupied * 100.0 / puestos.size();
        return new ApiDtos.OccupancyResponse(puestos.size(), available, occupied, reserved,
                percent, puestos.stream().map(AdminApiController::spaceDto).toList());
    }

    @PutMapping("/ocupacion/puestos/{id}")
    public ApiDtos.EspacioResponse updateOccupancy(@PathVariable Integer id,
                                                    @Valid @RequestBody ApiDtos.OccupancyUpdateRequest request,
                                                    HttpSession session) {
        ensureAdmin(session);
        Puesto puesto = puestoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se pudo actualizar el puesto."));
        String estado = request.estado() == null ? "" : request.estado().trim().toLowerCase(java.util.Locale.ROOT);
        if (!Arrays.asList("disponible", "reservado", "mantenimiento").contains(estado)) {
            throw new IllegalArgumentException("No se pudo actualizar el puesto.");
        }
        if ("ocupado".equalsIgnoreCase(puesto.getEstado())) {
            throw new IllegalArgumentException("Un puesto ocupado solo se libera registrando la salida del vehículo.");
        }
        puesto.setEstado(estado);
        puesto = puestoRepository.save(puesto);
        return spaceDto(puesto);
    }

    @GetMapping("/movimientos")
    public ApiDtos.MovimientosResponse movements(HttpSession session) {
        ensureAdmin(session);
        parqueaderoService.expirarReservas(LocalDateTime.now());
        var clientes = usuariosRepository.findByEstadoAndCorreoNotOrderByNombreAsc("activo", adminEmail).stream()
                .map(u -> new ApiDtos.ClientOptionResponse(u.getId_usuario(), u.getNombre(), u.getApellido(), u.getCorreo())).toList();
        return new ApiDtos.MovimientosResponse(movimientoRepository.countByFechaSalidaIsNull(),
                puestoRepository.countByEstado("disponible"),
                movimientoRepository.findTop100ByOrderByFechaIngresoDesc().stream().map(AdminApiController::movementDto).toList(),
                reservaRepository.findAllByOrderByHoraInicioDesc().stream().map(ReservaResponse::from).toList(),
                reservaRepository.findByEstadoOrderByHoraInicioAsc("reservada").stream().map(ReservaResponse::from).toList(),
                clientes);
    }

    @PostMapping("/movimientos/ingreso")
    public ApiDtos.MovimientoResponse registerEntry(@Valid @RequestBody ApiDtos.MovementEntryRequest request,
                                                    HttpSession session) {
        ensureAdmin(session);
        try {
            Movimiento movement = parqueaderoService.registrarIngreso(request.placa(), request.tipoVehiculo(), request.usuarioCliente());
            return movementDto(movement);
        } catch (IllegalArgumentException ex) {
            parqueaderoService.registrarIncidente("Error al registrar ingreso", ex.getMessage());
            throw ex;
        }
    }

    @PostMapping("/movimientos/reservas/{id}/ingreso")
    public ApiDtos.MovimientoResponse confirmReservationEntry(@PathVariable Integer id, HttpSession session) {
        ensureAdmin(session);
        try {
            return movementDto(parqueaderoService.confirmarIngresoReserva(id));
        } catch (IllegalArgumentException ex) {
            parqueaderoService.registrarIncidente("Error al confirmar ingreso", ex.getMessage());
            throw ex;
        }
    }

    @DeleteMapping("/movimientos/reservas/{id}")
    public ResponseEntity<Void> deleteReservation(@PathVariable Integer id, HttpSession session) {
        ensureAdmin(session);
        parqueaderoService.eliminarReservaAdministrador(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/movimientos/salida")
    public ApiDtos.PagoResponse registerExit(@Valid @RequestBody ApiDtos.MovementExitRequest request,
                                             HttpSession session) {
        ensureAdmin(session);
        try {
            return paymentDto(parqueaderoService.registrarSalida(request.placa(), request.metodo()));
        } catch (IllegalArgumentException ex) {
            parqueaderoService.registrarIncidente("Error al registrar salida", ex.getMessage());
            throw ex;
        }
    }

    @PostMapping("/movimientos/acceso-simulado")
    public ApiDtos.SimulatedAccessResponse simulatedAccess(@Valid @RequestBody ApiDtos.SimulatedAccessRequest request,
                                                          HttpSession session) {
        ensureAdmin(session);
        try {
            SimuladorAccesoService.Resultado result = simuladorAccesoService.procesarLectura(
                    request.lectura(), request.tipoLectura(), request.operacion(), request.metodoPago());
            return new ApiDtos.SimulatedAccessResponse(result.placa(), result.operacion(), result.estadoBarrera());
        } catch (IllegalArgumentException ex) {
            parqueaderoService.registrarIncidente("Error de acceso simulado", ex.getMessage());
            throw ex;
        }
    }

    @GetMapping("/pagos")
    public ApiDtos.PagosResponse payments(HttpSession session) {
        ensureAdmin(session);
        var pagos = pagoRepository.findTop100ByOrderByIdDesc();
        BigDecimal recaudo = pagos.stream().filter(p -> "pagado".equalsIgnoreCase(p.getEstadoPago()))
                .map(Pago::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal promedio = pagos.isEmpty() ? BigDecimal.ZERO
                : recaudo.divide(BigDecimal.valueOf(pagos.size()), 0, RoundingMode.HALF_UP);
        return new ApiDtos.PagosResponse(recaudo, pagos.size(), pagoRepository.countByEstadoPago("pendiente"),
                promedio, pagos.stream().map(AdminApiController::paymentDto).toList());
    }

    @PostMapping("/pagos/{id}/marcar")
    public ApiDtos.PagoResponse markPaymentPaid(@PathVariable Integer id,
                                                @RequestBody(required = false) ApiDtos.PaymentUpdateRequest request,
                                                HttpSession session) {
        ensureAdmin(session);
        String method = request == null ? null : request.metodo();
        return paymentDto(parqueaderoService.marcarPagoComoPagado(id, method));
    }

    @GetMapping("/alertas")
    public ApiDtos.AlertasResponse alerts(HttpSession session) {
        ensureAdmin(session);
        var pending = alertaRepository.findByResueltaAndNivelInOrderByFechaDesc(false, ALERT_TYPES);
        var resolved = alertaRepository.findByResueltaAndNivelInOrderByFechaDesc(true, ALERT_TYPES);
        return new ApiDtos.AlertasResponse(pending.size(), pending.stream().map(AdminApiController::alertDto).toList(),
                resolved.stream().map(AdminApiController::alertDto).toList());
    }

    @PostMapping("/alertas")
    public ApiDtos.AlertaResponse createAlert(@Valid @RequestBody ApiDtos.AlertCreateRequest request,
                                              HttpSession session) {
        ensureAdmin(session);
        if (request.titulo() == null || request.titulo().isBlank()
                || request.mensaje() == null || request.mensaje().isBlank()) {
            throw new IllegalArgumentException("Completa el título y el detalle de la alerta.");
        }
        return alertDto(parqueaderoService.crearAlerta(request.titulo(), request.mensaje(), request.nivel()));
    }

    @PostMapping("/alertas/{id}/resolver")
    public ApiDtos.AlertaResponse resolveAlert(@PathVariable Integer id, HttpSession session) {
        ensureAdmin(session);
        parqueaderoService.resolverAlerta(id);
        Alerta alert = alertaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la alerta."));
        return alertDto(alert);
    }

    @GetMapping("/fidelizacion")
    public ApiDtos.LoyaltyResponse loyalty(HttpSession session) {
        ensureAdmin(session);
        var clientes = usuariosRepository.findByEstadoAndCorreoNotOrderByNombreAsc("activo", adminEmail).stream()
                .map(cliente -> {
                    var fidelity = fidelizacionRepository.findByUsuario(cliente).orElse(null);
                    int points = fidelity == null ? 0 : fidelity.getPuntosAcumulados();
                    int visits = Math.toIntExact(movimientoRepository
                            .countByReserva_Usuario_CorreoAndFechaSalidaIsNotNull(cliente.getCorreo()));
                    return new ApiDtos.LoyaltyMemberResponse(cliente.getId_usuario(), cliente.getNombre(),
                            cliente.getApellido(), cliente.getCorreo(), points, visits,
                            fidelity == null ? "basico" : fidelity.getNivel());
                }).toList();
        int points = clientes.stream().mapToInt(c -> c.puntos() == null ? 0 : c.puntos()).sum();
        int visits = clientes.stream().mapToInt(c -> c.visitas() == null ? 0 : c.visitas()).sum();
        return new ApiDtos.LoyaltyResponse(clientes.size(), points, visits, clientes);
    }

    @GetMapping("/vehiculos/ubicacion")
    public ApiDtos.VehicleLocationResponse vehicleLocation(@RequestParam(required = false) String placa,
                                                           HttpSession session) {
        ensureAdmin(session);
        if (placa == null || placa.isBlank()) {
            throw new IllegalArgumentException("La placa es obligatoria.");
        }
        String normalized = placa.trim().replaceAll("\\s+", "");
        var movement = movimientoRepository
                .findFirstByVehiculo_PlacaIgnoreCaseAndFechaSalidaIsNullOrderByFechaIngresoDesc(normalized)
                .orElseThrow(() -> new IllegalArgumentException("No hay un ingreso activo para esa placa."));
        return new ApiDtos.VehicleLocationResponse(movement.getPlaca(), movement.getPuestoCodigo(),
                movement.getReserva() == null || movement.getReserva().getEspacio() == null
                        ? null : movement.getReserva().getEspacio().getZona(),
                movement.getReserva() == null || movement.getReserva().getEspacio() == null
                        ? null : movement.getReserva().getEspacio().getNivel(),
                movement.getFechaIngreso());
    }

    private void ensureAdmin(HttpSession session) {
        Usuarios user = session == null ? null : (Usuarios) session.getAttribute("authenticatedUser");
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Autenticación requerida.");
        }
        if (!user.getCorreo().equalsIgnoreCase(adminEmail)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Acceso denegado. Se requiere rol administrativo.");
        }
    }

    private static ApiDtos.EspacioResponse spaceDto(Puesto puesto) {
        return new ApiDtos.EspacioResponse(puesto.getId(), puesto.getCodigo(), puesto.getZona(),
                puesto.getNivel(), puesto.getEstado());
    }

    private static ApiDtos.MovimientoResponse movementDto(Movimiento movement) {
        return new ApiDtos.MovimientoResponse(movement.getId(), movement.getPlaca(), movement.getTipoVehiculo(),
                movement.getUsuarioCliente(), movement.getPuestoCodigo(), movement.getFechaIngreso(),
                movement.getFechaSalida(), movement.getMetodoAcceso(), movement.getEstado());
    }

    private static ApiDtos.PagoResponse paymentDto(Pago payment) {
        return new ApiDtos.PagoResponse(payment.getId(), payment.getReferencia(),
                payment.getReserva() == null ? null : payment.getReserva().getCodigo(), payment.getMetodo(),
                payment.getValor(), payment.getFecha(), payment.getEstado());
    }

    private static ApiDtos.AlertaResponse alertDto(Alerta alert) {
        return new ApiDtos.AlertaResponse(alert.getId(), alert.getTitulo(), alert.getMensaje(),
                alert.getNivel(), alert.getFecha(), alert.isResuelta());
    }
}
