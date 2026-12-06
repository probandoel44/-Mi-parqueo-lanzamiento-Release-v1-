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
import com.appmiparqueo.appmiparqueo.repository.ReservaRepository;
import com.appmiparqueo.appmiparqueo.repository.UsuariosRepository;
import com.appmiparqueo.appmiparqueo.repository.VehiculoRepository;
import com.appmiparqueo.appmiparqueo.service.ParqueaderoService;
import java.time.LocalDateTime;
import java.util.List;
import javax.servlet.http.HttpSession;
import javax.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class ClientApiController {
    private final UsuariosRepository usuariosRepository;
    private final VehiculoRepository vehiculoRepository;
    private final ReservaRepository reservaRepository;
    private final MovimientoRepository movimientoRepository;
    private final PagoRepository pagoRepository;
    private final FidelizacionRepository fidelizacionRepository;
    private final AlertaRepository alertaRepository;
    private final ParqueaderoService parqueaderoService;

    public ClientApiController(UsuariosRepository usuariosRepository, VehiculoRepository vehiculoRepository,
                               ReservaRepository reservaRepository, MovimientoRepository movimientoRepository,
                               PagoRepository pagoRepository, FidelizacionRepository fidelizacionRepository,
                               AlertaRepository alertaRepository, ParqueaderoService parqueaderoService) {
        this.usuariosRepository = usuariosRepository;
        this.vehiculoRepository = vehiculoRepository;
        this.reservaRepository = reservaRepository;
        this.movimientoRepository = movimientoRepository;
        this.pagoRepository = pagoRepository;
        this.fidelizacionRepository = fidelizacionRepository;
        this.alertaRepository = alertaRepository;
        this.parqueaderoService = parqueaderoService;
    }

    @GetMapping("/client/dashboard")
    public ApiDtos.ClientDashboardResponse dashboard(HttpSession session) {
        Usuarios user = requireClient(session);
        parqueaderoService.expirarReservas(LocalDateTime.now());

        Usuarios persisted = usuariosRepository.findById(user.getId_usuario())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cuenta no encontrada."));
        var fidelity = fidelizacionRepository.findByUsuario(persisted).orElse(null);
        int points = fidelity == null ? 0 : fidelity.getPuntosAcumulados();
        int visits = Math.toIntExact(movimientoRepository
                .countByReserva_Usuario_CorreoAndFechaSalidaIsNotNull(persisted.getCorreo()));

        LocalDateTime start = LocalDateTime.now().withSecond(0).withNano(0);
        LocalDateTime end = start.plusHours(1);
        List<Puesto> spaces = parqueaderoService.consultarDisponibilidad(start, end);

        var vehicles = vehiculoRepository.findByUsuarioAndActivoTrueOrderByPlacaAsc(persisted).stream()
                .map(ClientApiController::vehicleDto).toList();
        var reservations = reservaRepository.findByUsuarioOrderByHoraInicioDesc(persisted).stream()
                .map(ReservaResponse::from).toList();
        var movements = movimientoRepository.findByReserva_Usuario_CorreoOrderByFechaIngresoDesc(persisted.getCorreo()).stream()
                .map(ClientApiController::movementDto).toList();
        var payments = pagoRepository.findByReserva_Usuario_CorreoOrderByIdDesc(persisted.getCorreo()).stream()
                .map(ClientApiController::paymentDto).toList();
        var notifications = alertaRepository
                .findByUsuarioAndNivelStartingWithOrderByFechaDesc(persisted, "RESERVA_").stream()
                .map(ClientApiController::notificationDto).toList();

        var profile = new ApiDtos.ProfileResponse(persisted.getId_usuario(), persisted.getNombre(), persisted.getApellido(),
                persisted.getCorreo(), persisted.getTelefono(), visits, points);
        return new ApiDtos.ClientDashboardResponse(profile, visits, points, spaces.size(), vehicles,
                reservations, movements, payments, notifications);
    }

    @PutMapping("/client/profile")
    public ApiDtos.ProfileResponse updateProfile(@Valid @RequestBody ApiDtos.ProfileRequest request,
                                                  HttpSession session) {
        Usuarios user = requireClient(session);
        String nombre = request.nombre() == null ? "" : request.nombre().trim();
        String apellido = request.apellido() == null ? "" : request.apellido().trim();
        if (nombre.isBlank() || apellido.isBlank() || nombre.length() > 80 || apellido.length() > 80) {
            throw new IllegalArgumentException("Ingresa nombre y apellido (máximo 80 caracteres cada uno).");
        }
        Usuarios persisted = usuariosRepository.findById(user.getId_usuario())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cuenta no encontrada."));
        persisted.setNombre(nombre);
        persisted.setApellido(apellido);
        persisted = usuariosRepository.save(persisted);
        session.setAttribute("authenticatedUser", persisted);

        var fidelity = fidelizacionRepository.findByUsuario(persisted).orElse(null);
        int points = fidelity == null ? 0 : fidelity.getPuntosAcumulados();
        int visits = Math.toIntExact(movimientoRepository
                .countByReserva_Usuario_CorreoAndFechaSalidaIsNotNull(persisted.getCorreo()));
        return new ApiDtos.ProfileResponse(persisted.getId_usuario(), persisted.getNombre(), persisted.getApellido(),
                persisted.getCorreo(), persisted.getTelefono(), visits, points);
    }

    @GetMapping("/client/disponibilidad")
    public List<ApiDtos.EspacioResponse> disponibilidad(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime horaInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime horaFin,
            HttpSession session) {
        requireClient(session);
        try {
            return parqueaderoService.consultarDisponibilidad(horaInicio, horaFin).stream()
                    .map(ClientApiController::spaceDto).toList();
        } catch (IllegalArgumentException ex) {
            throw ex;
        }
    }

    @DeleteMapping("/client/vehicles/{id}/physical")
    public ResponseEntity<Void> deleteVehicle(@PathVariable Integer id, HttpSession session) {
        Usuarios user = requireClient(session);
        parqueaderoService.eliminarVehiculo(user, id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/client/reservas/{id}/physical")
    public ResponseEntity<Void> deleteReservation(@PathVariable Integer id, HttpSession session) {
        Usuarios user = requireClient(session);
        parqueaderoService.eliminarReserva(user, id);
        return ResponseEntity.noContent().build();
    }

    private Usuarios requireClient(HttpSession session) {
        Usuarios user = session == null ? null : (Usuarios) session.getAttribute("authenticatedUser");
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Autenticación requerida.");
        }
        return user;
    }

    private static ApiDtos.VehiculoResponse vehicleDto(com.appmiparqueo.appmiparqueo.model.Vehiculo vehicle) {
        return new ApiDtos.VehiculoResponse(vehicle.getId(), vehicle.getPlaca(), vehicle.getTipoVehiculo(),
                vehicle.getMarca(), vehicle.getModelo(), vehicle.getColor(), vehicle.getCodigoQr(), vehicle.isActivo());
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

    private static ApiDtos.ReservaNotificationResponse notificationDto(Alerta alert) {
        return new ApiDtos.ReservaNotificationResponse(alert.getId(), alert.getTitulo(),
                alert.getMensaje(), alert.getFecha());
    }
}
