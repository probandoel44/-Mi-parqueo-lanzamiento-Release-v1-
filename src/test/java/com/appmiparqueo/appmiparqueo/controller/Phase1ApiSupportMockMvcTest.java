package com.appmiparqueo.appmiparqueo.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.appmiparqueo.appmiparqueo.config.CorsConfig;
import com.appmiparqueo.appmiparqueo.config.RoleAccessConfiguration;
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
import com.appmiparqueo.appmiparqueo.service.DisponibilidadEventPublisher;
import com.appmiparqueo.appmiparqueo.service.ParqueaderoService;
import com.appmiparqueo.appmiparqueo.service.SimuladorAccesoService;
import com.appmiparqueo.appmiparqueo.service.UsuariosAdminService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {
        AuthController.class,
        ClientApiController.class,
        AdminApiController.class,
        UsuariosPhysicalDeleteController.class,
        RefreshEventsController.class
})
@Import({CorsConfig.class, RoleAccessConfiguration.class})
@TestPropertySource(properties = {
        "app.cors.allowed-origins=http://localhost:8081,http://localhost:3000",
        "app.admin.email=admin@miparqueo.local"
})
class Phase1ApiSupportMockMvcTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean UsuariosRepository usuariosRepository;
    @MockBean VehiculoRepository vehiculoRepository;
    @MockBean ReservaRepository reservaRepository;
    @MockBean MovimientoRepository movimientoRepository;
    @MockBean PagoRepository pagoRepository;
    @MockBean PuestoRepository puestoRepository;
    @MockBean AlertaRepository alertaRepository;
    @MockBean FidelizacionRepository fidelizacionRepository;
    @MockBean ParqueaderoService parqueaderoService;
    @MockBean SimuladorAccesoService simuladorAccesoService;
    @MockBean UsuariosAdminService usuariosAdminService;
    @MockBean DisponibilidadEventPublisher disponibilidadEventPublisher;
    @MockBean PasswordEncoder passwordEncoder;
    @MockBean(name = "initializeParkingDatabase")
    private CommandLineRunner initializeParkingDatabase;

    private MockHttpSession clientSession;
    private MockHttpSession adminSession;

    @BeforeEach
    void setUp() {
        Usuarios client = new Usuarios();
        client.setId_usuario(10);
        client.setNombre("Ana");
        client.setApellido("Cliente");
        client.setCorreo("cliente@miparqueo.local");
        client.setTelefono("3001234567");
        client.setRol(3L);
        clientSession = new MockHttpSession();
        clientSession.setAttribute("authenticatedUser", client);

        Usuarios admin = new Usuarios();
        admin.setId_usuario(1);
        admin.setNombre("Admin");
        admin.setApellido("Principal");
        admin.setCorreo("admin@miparqueo.local");
        admin.setRol(1L);
        adminSession = new MockHttpSession();
        adminSession.setAttribute("authenticatedUser", admin);

        when(usuariosRepository.findById(10)).thenReturn(Optional.of(client));
        when(fidelizacionRepository.findByUsuario(any(Usuarios.class))).thenReturn(Optional.empty());
        when(movimientoRepository.countByReserva_Usuario_CorreoAndFechaSalidaIsNotNull(anyString())).thenReturn(0L);
        when(pagoRepository.findTop100ByOrderByIdDesc()).thenReturn(List.of());
        when(reservaRepository.findAllByOrderByHoraInicioDesc()).thenReturn(List.of());
        when(reservaRepository.findByEstadoOrderByHoraInicioAsc("reservada")).thenReturn(List.of());
        when(puestoRepository.findAllByOrderByCodigoAsc()).thenReturn(List.of());
    }

    @Test
    void authSessionAndLogoutUseSession() throws Exception {
        mockMvc.perform(get("/api/auth/session").session(clientSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("cliente@miparqueo.local"));

        mockMvc.perform(post("/api/auth/logout").session(clientSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").exists());

        mockMvc.perform(get("/api/auth/session"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").exists());
    }

    @Test
    void clientDashboardAvailabilityProfileAndPhysicalDeletes() throws Exception {
        mockMvc.perform(get("/api/client/dashboard").session(clientSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.espaciosDisponibles").value(0));

        mockMvc.perform(get("/api/client/disponibilidad")
                        .session(clientSession)
                        .param("horaInicio", "2030-01-01T10:00:00")
                        .param("horaFin", "2030-01-01T11:00:00"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/client/profile")
                        .session(clientSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Ana\",\"apellido\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").exists());

        mockMvc.perform(delete("/api/client/vehicles/99/physical").session(clientSession))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/client/reservas/99/physical").session(clientSession))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/client/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value(401));

        mockMvc.perform(get("/api/client/dashboard").session(adminSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value(403));
    }

    @Test
    void adminReadEndpointsAndAdminSecurity() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard").session(adminSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/ocupacion").session(adminSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/movimientos").session(adminSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/pagos").session(adminSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/alertas").session(adminSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/fidelizacion").session(adminSession))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/dashboard").session(clientSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value(403));
        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value(401));
    }

    @Test
    void adminOccupancyAndAlertInvalidData() throws Exception {
        Puesto puesto = new Puesto();
        puesto.setId(5);
        puesto.setCodigo("A-05");
        puesto.setEstado("disponible");
        when(puestoRepository.findById(5)).thenReturn(Optional.of(puesto));
        when(puestoRepository.save(any(Puesto.class))).thenReturn(puesto);

        mockMvc.perform(put("/api/admin/ocupacion/puestos/5")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"mantenimiento\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("A-05"));

        mockMvc.perform(put("/api/admin/ocupacion/puestos/5")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"ocupado\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(400));

        mockMvc.perform(post("/api/admin/alertas")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"\",\"mensaje\":\"Detalle\",\"nivel\":\"INFO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").exists());
    }

    @Test
    void vehicleLocationMovementAndPhysicalUserRoutes() throws Exception {
        mockMvc.perform(get("/api/admin/vehiculos/ubicacion")
                        .session(adminSession)
                        .param("placa", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(400));

        doThrow(new IllegalArgumentException("La placa es obligatoria."))
                .when(parqueaderoService).registrarIngreso("", "automovil", "cliente@miparqueo.local");
        mockMvc.perform(post("/api/admin/movimientos/ingreso")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"placa\":\"\",\"tipoVehiculo\":\"automovil\",\"usuarioCliente\":\"cliente@miparqueo.local\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").exists());

        mockMvc.perform(delete("/api/usuarios/10/physical").session(adminSession))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/usuarios/10/physical").session(clientSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value(403));
        mockMvc.perform(delete("/api/usuarios/10/physical"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value(401));
    }

    @Test
    void availabilityInvalidRangeAndSseSession() throws Exception {
        when(parqueaderoService.consultarDisponibilidad(any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenThrow(new IllegalArgumentException("La reserva debe durar entre 1 minuto y 30 días."));

        mockMvc.perform(get("/api/client/disponibilidad")
                        .session(clientSession)
                        .param("horaInicio", "2030-01-01T10:00:00")
                        .param("horaFin", "2030-01-01T10:00:00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").exists());

        mockMvc.perform(get("/api/eventos").session(clientSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/eventos"))
                .andExpect(status().isUnauthorized());
    }
}
