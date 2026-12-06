package com.appmiparqueo.appmiparqueo.controller;

import com.appmiparqueo.appmiparqueo.dto.ReservaCreateRequest;
import com.appmiparqueo.appmiparqueo.dto.ReservaResponse;
import com.appmiparqueo.appmiparqueo.dto.ReservaUpdateRequest;
import com.appmiparqueo.appmiparqueo.model.Reserva;
import com.appmiparqueo.appmiparqueo.model.Usuarios;
import com.appmiparqueo.appmiparqueo.repository.ReservaRepository;
import com.appmiparqueo.appmiparqueo.service.ParqueaderoService;
import java.util.List;
import java.util.Locale;
import javax.servlet.http.HttpSession;
import javax.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/reservas")
public class ReservaApiController {

    private final ReservaRepository reservaRepository;
    private final ParqueaderoService parqueaderoService;
    private final String adminEmail;

    public ReservaApiController(ReservaRepository reservaRepository, ParqueaderoService parqueaderoService,
            @Value("${app.admin.email}") String adminEmail) {
        this.reservaRepository = reservaRepository;
        this.parqueaderoService = parqueaderoService;
        this.adminEmail = adminEmail;
    }

    @GetMapping
    public List<ReservaResponse> listar(HttpSession session) {
        Usuarios cliente = obtenerCliente(session);
        return reservaRepository.findByUsuarioOrderByHoraInicioDesc(cliente).stream()
                .map(ReservaResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public ReservaResponse obtener(@PathVariable Integer id, HttpSession session) {
        Usuarios cliente = obtenerCliente(session);
        return ReservaResponse.from(obtenerReservaPropia(id, cliente));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservaResponse crear(@Valid @RequestBody ReservaCreateRequest request, HttpSession session) {
        Usuarios cliente = obtenerCliente(session);
        Reserva reserva = parqueaderoService.reservarEspacio(cliente, request.vehiculoId(),
                request.puestoId(), request.horaInicio(), request.horaFin());
        return ReservaResponse.from(reserva);
    }

    @PutMapping("/{id}")
    public ReservaResponse extender(@PathVariable Integer id,
            @Valid @RequestBody ReservaUpdateRequest request, HttpSession session) {
        Usuarios cliente = obtenerCliente(session);
        obtenerReservaPropia(id, cliente);
        Reserva reserva = parqueaderoService.extenderReserva(cliente, id, request.horaFin());
        return ReservaResponse.from(reserva);
    }

    @DeleteMapping("/{id}")
    public ReservaResponse cancelar(@PathVariable Integer id, HttpSession session) {
        Usuarios cliente = obtenerCliente(session);
        obtenerReservaPropia(id, cliente);
        parqueaderoService.cancelarReserva(cliente, id);
        return ReservaResponse.from(obtenerReservaPropia(id, cliente));
    }

    private Usuarios obtenerCliente(HttpSession session) {
        Usuarios usuario = session == null ? null : (Usuarios) session.getAttribute("authenticatedUser");
        if (usuario == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Autenticación requerida.");
        }
        if (usuario.getCorreo().toLowerCase(Locale.ROOT).equals(adminEmail.toLowerCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "La API de reservas requiere una cuenta cliente.");
        }
        return usuario;
    }

    private Reserva obtenerReservaPropia(Integer id, Usuarios cliente) {
        return reservaRepository.findByIdAndUsuario(id, cliente)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No se encontró la reserva."));
    }
}