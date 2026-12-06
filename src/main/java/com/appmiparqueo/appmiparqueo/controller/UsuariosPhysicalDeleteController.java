package com.appmiparqueo.appmiparqueo.controller;

import com.appmiparqueo.appmiparqueo.model.Usuarios;
import com.appmiparqueo.appmiparqueo.service.UsuariosAdminService;
import javax.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/usuarios")
public class UsuariosPhysicalDeleteController {
    private final UsuariosAdminService usuariosAdminService;
    private final String adminEmail;

    public UsuariosPhysicalDeleteController(UsuariosAdminService usuariosAdminService,
                                            @Value("${app.admin.email}") String adminEmail) {
        this.usuariosAdminService = usuariosAdminService;
        this.adminEmail = adminEmail;
    }

    @DeleteMapping("/{id}/physical")
    public ResponseEntity<Void> eliminarFisicamente(@PathVariable Integer id, HttpSession session) {
        Usuarios user = session == null ? null : (Usuarios) session.getAttribute("authenticatedUser");
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Autenticación requerida.");
        }
        if (!user.getCorreo().equalsIgnoreCase(adminEmail)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Acceso denegado. Se requiere rol administrativo.");
        }
        usuariosAdminService.eliminarUsuario(id);
        return ResponseEntity.noContent().build();
    }
}
