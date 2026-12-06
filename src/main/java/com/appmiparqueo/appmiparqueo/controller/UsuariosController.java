package com.appmiparqueo.appmiparqueo.controller;

import com.appmiparqueo.appmiparqueo.model.Usuarios;
import com.appmiparqueo.appmiparqueo.repository.UsuariosRepository;
import java.util.List;
import com.appmiparqueo.appmiparqueo.service.DisponibilidadEventPublisher;
import javax.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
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
@RequestMapping("/api/usuarios")
public class UsuariosController {
    private final UsuariosRepository usuariosRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final DisponibilidadEventPublisher eventPublisher;

    public UsuariosController(UsuariosRepository usuariosRepository, PasswordEncoder passwordEncoder,
            @Value("${app.admin.email}") String adminEmail, DisponibilidadEventPublisher eventPublisher) {
        this.usuariosRepository = usuariosRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.eventPublisher = eventPublisher;
    }

    @GetMapping
    public List<Usuarios> getAll(HttpSession session) {
        ensureAdmin(session);
        List<Usuarios> users = usuariosRepository.findAll();
        users.forEach(this::setTransientFields);
        return users;
    }

    @GetMapping("/{id}")
    public Usuarios getById(@PathVariable Integer id, HttpSession session) {
        ensureAdmin(session);
        Usuarios user = usuariosRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        setTransientFields(user);
        return user;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Usuarios create(@RequestBody Usuarios user, HttpSession session) {
        ensureAdmin(session);
        if (user == null
                || user.getNombre() == null || user.getNombre().isBlank()
                || user.getApellido() == null || user.getApellido().isBlank()
                || user.getCorreo() == null || user.getCorreo().isBlank()
                || user.getTelefono() == null || user.getTelefono().isBlank()
                || user.getContrasena() == null || user.getContrasena().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Nombre, apellido, correo, teléfono y contraseña son obligatorios.");
        }
        if (usuariosRepository.findByCorreo(user.getCorreo().trim()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado.");
        }
        user.setCorreo(user.getCorreo().trim().toLowerCase());
        user.setContrasenaHash(passwordEncoder.encode(user.getContrasena()));
        user.setContrasena(null);
        user.setEstado("activo");
        Usuarios saved = usuariosRepository.save(user);
        eventPublisher.publishAfterCommit();
        return saved;
    }

    @PutMapping("/{id}")
    public Usuarios update(@PathVariable Integer id, @RequestBody Usuarios changes, HttpSession session) {
        ensureAdmin(session);
        if (changes == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del usuario son obligatorios.");
        }
        Usuarios user = usuariosRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
        if (changes.getNombre() != null) {
            if (changes.getNombre().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre no puede estar vacío.");
            }
            user.setNombre(changes.getNombre().trim());
        }
        if (changes.getApellido() != null) {
            if (changes.getApellido().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El apellido no puede estar vacío.");
            }
            user.setApellido(changes.getApellido().trim());
        }
        if (changes.getTelefono() != null) {
            if (changes.getTelefono().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El teléfono no puede estar vacío.");
            }
            user.setTelefono(changes.getTelefono().trim());
        }
        if (changes.getCorreo() != null && !changes.getCorreo().isBlank()) {
            String email = changes.getCorreo().trim().toLowerCase();
            usuariosRepository.findByCorreo(email).ifPresent(existing -> {
                if (!existing.getId_usuario().equals(id)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado.");
                }
            });
            user.setCorreo(email);
        }
        if (changes.getContrasena() != null && !changes.getContrasena().isBlank()) {
            user.setContrasenaHash(passwordEncoder.encode(changes.getContrasena()));
        }
        setTransientFields(user);
        Usuarios saved = usuariosRepository.save(user);
        eventPublisher.publishAfterCommit();
        return saved;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id, HttpSession session) {
        ensureAdmin(session);
        Usuarios user = usuariosRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (user.getCorreo().equalsIgnoreCase(adminEmail)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No se puede eliminar la cuenta administradora.");
        }
        user.setEstado("inactivo");
        usuariosRepository.save(user);
        eventPublisher.publishAfterCommit();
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

    private void setTransientFields(Usuarios user) {
        user.setUsuario(user.getCorreo());
        user.setRol(user.getCorreo().equalsIgnoreCase(adminEmail) ? 1L : 3L);
        user.setContrasena(null);
    }
}