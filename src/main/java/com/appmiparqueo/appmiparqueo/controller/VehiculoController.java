package com.appmiparqueo.appmiparqueo.controller;

import com.appmiparqueo.appmiparqueo.model.Usuarios;
import com.appmiparqueo.appmiparqueo.model.Vehiculo;
import com.appmiparqueo.appmiparqueo.repository.UsuariosRepository;
import com.appmiparqueo.appmiparqueo.repository.VehiculoRepository;
import com.appmiparqueo.appmiparqueo.service.ParqueaderoService;
import com.appmiparqueo.appmiparqueo.service.DisponibilidadEventPublisher;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import javax.servlet.http.HttpSession;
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
@RequestMapping("/api/vehiculos")
public class VehiculoController {

    private final VehiculoRepository vehiculoRepository;
    private final UsuariosRepository usuariosRepository;
    private final ParqueaderoService parqueaderoService;
    private final String adminEmail;
    private final DisponibilidadEventPublisher eventPublisher;

    public VehiculoController(VehiculoRepository vehiculoRepository,
                              UsuariosRepository usuariosRepository,
                              ParqueaderoService parqueaderoService,
                              @Value("${app.admin.email}") String adminEmail,
                              DisponibilidadEventPublisher eventPublisher) {
        this.vehiculoRepository = vehiculoRepository;
        this.usuariosRepository = usuariosRepository;
        this.parqueaderoService = parqueaderoService;
        this.adminEmail = adminEmail;
        this.eventPublisher = eventPublisher;
    }

    @GetMapping
    public List<Vehiculo> getAll(HttpSession session) {
        Usuarios user = getAuthenticatedUser(session);
        if (user.getCorreo().equalsIgnoreCase(adminEmail)) {
            return vehiculoRepository.findAllByActivoTrueOrderByPlacaAsc();
        }
        return vehiculoRepository.findByUsuarioAndActivoTrueOrderByPlacaAsc(user);
    }

    @GetMapping("/{id}")
    public Vehiculo getById(@PathVariable Integer id, HttpSession session) {
        Vehiculo vehiculo = findActiveById(id);
        Usuarios user = getAuthenticatedUser(session);
        ensureOwnerOrAdmin(vehiculo, user);
        return vehiculo;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Vehiculo create(@RequestBody VehiculoRequest request, HttpSession session) {
        if (request == null) {
            throw badRequest("Los datos del vehículo son obligatorios.");
        }
        Usuarios user = getAuthenticatedUser(session);
        Integer usuarioId = request.getUsuarioId() != null
                ? request.getUsuarioId()
                : user.getId_usuario();
        if (!user.getCorreo().equalsIgnoreCase(adminEmail)
                && !usuarioId.equals(user.getId_usuario())) {
            throw forbidden("Solo puedes registrar vehículos en tu propia cuenta.");
        }
        Usuarios usuario = usuariosRepository.findById(usuarioId)
                .orElseThrow(() -> notFound("No se encontró la cuenta cliente."));
        try {
            Vehiculo saved = parqueaderoService.registrarVehiculo(usuario, request.getPlaca(),
                    request.getTipo(), request.getMarca(), request.getModelo(), request.getColor());
            eventPublisher.publishAfterCommit();
            return saved;
        } catch (IllegalArgumentException ex) {
            if (ex.getMessage() != null && ex.getMessage().toLowerCase().contains("placa ya está registrada")) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage());
            }
            throw badRequest(ex.getMessage());
        }
    }

    @PutMapping("/{id}")
    public Vehiculo update(@PathVariable Integer id, @RequestBody VehiculoRequest changes, HttpSession session) {
        Vehiculo vehiculo = findActiveById(id);
        ensureOwnerOrAdmin(vehiculo, getAuthenticatedUser(session));
        if (changes == null) {
            throw badRequest("Los datos del vehículo son obligatorios.");
        }

        if (changes.getPlaca() != null) {
            String placa = changes.getPlaca().trim().toUpperCase(java.util.Locale.ROOT);
            if (placa.isBlank()) {
                throw badRequest("La placa es obligatoria.");
            }
            vehiculoRepository.findByPlacaIgnoreCaseAndActivoTrue(placa).ifPresent(existing -> {
                if (!existing.getId().equals(id)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "La placa ya está registrada.");
                }
            });
            vehiculo.setPlaca(placa);
        }
        if (changes.getTipo() != null) vehiculo.setTipoVehiculo(changes.getTipo().trim());
        if (changes.getMarca() != null) vehiculo.setMarca(changes.getMarca().trim());
        if (changes.getModelo() != null) vehiculo.setModelo(changes.getModelo().trim());
        if (changes.getColor() != null) vehiculo.setColor(changes.getColor().trim());

        if (vehiculo.getTipoVehiculo() == null || vehiculo.getTipoVehiculo().isBlank()) {
            throw badRequest("El tipo de vehículo es obligatorio.");
        }
        Vehiculo saved = vehiculoRepository.save(vehiculo);
        eventPublisher.publishAfterCommit();
        return saved;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id, HttpSession session) {
        Vehiculo vehiculo = findActiveById(id);
        ensureOwnerOrAdmin(vehiculo, getAuthenticatedUser(session));
        vehiculo.setActivo(false);
        vehiculoRepository.save(vehiculo);
        eventPublisher.publishAfterCommit();
    }

    private Vehiculo findActiveById(Integer id) {
        Vehiculo vehiculo = vehiculoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehículo no encontrado."));
        if (!vehiculo.isActivo()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehículo no encontrado.");
        }
        return vehiculo;
    }

    private Usuarios getAuthenticatedUser(HttpSession session) {
        Usuarios user = session == null ? null : (Usuarios) session.getAttribute("authenticatedUser");
        if (user == null) {
            throw unauthorized("Autenticación requerida.");
        }
        return user;
    }

    private void ensureOwnerOrAdmin(Vehiculo vehiculo, Usuarios user) {
        if (!user.getCorreo().equalsIgnoreCase(adminEmail)
                && !vehiculo.getUsuario().getId_usuario().equals(user.getId_usuario())) {
            throw forbidden("No tienes permiso para modificar este vehículo.");
        }
    }

    private static ResponseStatusException unauthorized(String message) {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, message);
    }

    private static ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, message);
    }

    private static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,
                message == null ? "Datos inválidos." : message);
    }

    @Getter
    @Setter
    public static class VehiculoRequest {
        private Integer usuarioId;
        private String placa;
        private String tipo;
        private String marca;
        private String modelo;
        private String color;
    }
}
