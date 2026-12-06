package com.appmiparqueo.appmiparqueo.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.appmiparqueo.appmiparqueo.config.CorsConfig;
import com.appmiparqueo.appmiparqueo.config.RoleAccessConfiguration;
import com.appmiparqueo.appmiparqueo.model.Puesto;
import com.appmiparqueo.appmiparqueo.model.Reserva;
import com.appmiparqueo.appmiparqueo.model.Usuarios;
import com.appmiparqueo.appmiparqueo.model.Vehiculo;
import com.appmiparqueo.appmiparqueo.repository.FidelizacionRepository;
import com.appmiparqueo.appmiparqueo.repository.ParqueaderoRepository;
import com.appmiparqueo.appmiparqueo.repository.PuestoRepository;
import com.appmiparqueo.appmiparqueo.repository.ReservaRepository;
import com.appmiparqueo.appmiparqueo.repository.UsuariosRepository;
import com.appmiparqueo.appmiparqueo.repository.VehiculoRepository;
import com.appmiparqueo.appmiparqueo.controller.ReservaApiController;
import com.appmiparqueo.appmiparqueo.service.DisponibilidadEventPublisher;
import com.appmiparqueo.appmiparqueo.service.ParqueaderoService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {UsuariosController.class, VehiculoController.class, ReservaApiController.class})
@Import({CorsConfig.class, RoleAccessConfiguration.class})
@TestPropertySource(properties = "app.cors.allowed-origins=http://localhost:8081,http://localhost:3000")
class ApiRestMockMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UsuariosRepository usuariosRepository;

    @MockBean
    private VehiculoRepository vehiculoRepository;

        @MockBean
        private ReservaRepository reservaRepository;

    @MockBean
    private FidelizacionRepository fidelizacionRepository;

    @MockBean
    private ParqueaderoRepository parqueaderoRepository;

    @MockBean
    private PuestoRepository puestoRepository;

    @MockBean
    private ParqueaderoService parqueaderoService;

        @MockBean
        private DisponibilidadEventPublisher disponibilidadEventPublisher;

    @MockBean
    private PasswordEncoder passwordEncoder;

    @MockBean(name = "initializeParkingDatabase")
    private CommandLineRunner initializeParkingDatabase;

    private Vehiculo vehiculo;
        private Reserva reserva;
        private Usuarios cliente;
    private MockHttpSession userSession;

    @BeforeEach
    void setUp() {
        cliente = new Usuarios();
        cliente.setId_usuario(1);
        cliente.setCorreo("cliente@miparqueo.local");

        vehiculo = new Vehiculo();
        vehiculo.setId(10);
        vehiculo.setUsuario(cliente);
        vehiculo.setPlaca("ABC123");
        vehiculo.setTipoVehiculo("automovil");
        vehiculo.setMarca("Toyota");
        vehiculo.setModelo("Corolla");
        vehiculo.setColor("Rojo");
        vehiculo.setActivo(true);

        Puesto puesto = new Puesto();
        puesto.setId(5);
        puesto.setCodigo("A-05");
        puesto.setZona("Nivel 1");

        reserva = new Reserva();
        reserva.setId(20);
        reserva.setUsuario(cliente);
        reserva.setVehiculo(vehiculo);
        reserva.setEspacio(puesto);
        reserva.setCodigo("RES-12345678");
        reserva.setHoraInicio(LocalDateTime.of(2030, 1, 1, 10, 0));
        reserva.setHoraFinEstimada(LocalDateTime.of(2030, 1, 1, 11, 0));
        reserva.setEstado("reservada");

        userSession = new MockHttpSession();
        userSession.setAttribute("authenticatedUser", cliente);
    }

    @Test
    void optionsUsuariosAllowsConfiguredCorsOriginsAndMethods() throws Exception {
        mockMvc.perform(options("/api/usuarios")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PUT")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Content-Type,Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS,
                        containsString("GET")))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS,
                        containsString("POST")))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS,
                        containsString("PUT")))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS,
                        containsString("DELETE")))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS,
                        containsString("Content-Type")))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS,
                        containsString("Authorization")));
    }

    @Test
    void vehiculoCrudCycleReturnsExpectedResponses() throws Exception {
        Usuarios usuario = new Usuarios();
        usuario.setId_usuario(1);

        when(usuariosRepository.findById(1)).thenReturn(Optional.of(usuario));
        when(parqueaderoService.registrarVehiculo(any(Usuarios.class), anyString(), anyString(),
                any(), any(), any())).thenReturn(vehiculo);

        mockMvc.perform(post("/api/vehiculos").session(userSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":1,\"placa\":\"ABC123\",\"tipo\":\"automovil\","
                                + "\"marca\":\"Toyota\",\"modelo\":\"Corolla\",\"color\":\"Rojo\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.placa").value("ABC123"));

        when(vehiculoRepository.findByUsuarioAndActivoTrueOrderByPlacaAsc(any(Usuarios.class)))
                .thenReturn(List.of(vehiculo));
        mockMvc.perform(get("/api/vehiculos").session(userSession).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));

        when(vehiculoRepository.findById(10)).thenReturn(Optional.of(vehiculo));
        mockMvc.perform(get("/api/vehiculos/10").session(userSession).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placa").value("ABC123"));

        when(vehiculoRepository.findByPlacaIgnoreCaseAndActivoTrue(anyString())).thenReturn(Optional.empty());
        when(vehiculoRepository.save(any(Vehiculo.class))).thenReturn(vehiculo);
        mockMvc.perform(put("/api/vehiculos/10").session(userSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"placa\":\"XYZ789\",\"tipo\":\"camioneta\","
                                + "\"marca\":\"Mazda\",\"modelo\":\"CX-5\",\"color\":\"Azul\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));

        mockMvc.perform(delete("/api/vehiculos/10").session(userSession))
                .andExpect(status().isNoContent());

        when(vehiculoRepository.findById(10)).thenReturn(Optional.of(vehiculo));
        vehiculo.setActivo(false);
        mockMvc.perform(get("/api/vehiculos/10").session(userSession).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());

        verify(vehiculoRepository, org.mockito.Mockito.times(2)).save(any(Vehiculo.class));
        verify(parqueaderoService).registrarVehiculo(any(Usuarios.class), anyString(), anyString(),
                any(), any(), any());
    }

    @Test
    void reservaCrudEndpointsUseTheAuthenticatedClientAndReturnDtos() throws Exception {
        when(parqueaderoService.reservarEspacio(any(Usuarios.class), eq(10), eq(5),
                any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(reserva);

        mockMvc.perform(post("/api/reservas").session(userSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehiculoId\":10,\"puestoId\":5,"
                                + "\"horaInicio\":\"2030-01-01T10:00:00\","
                                + "\"horaFin\":\"2030-01-01T11:00:00\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(20))
                .andExpect(jsonPath("$.codigo").value("RES-12345678"))
                .andExpect(jsonPath("$.estado").value("reservada"))
                .andExpect(jsonPath("$.vehiculo.placa").value("ABC123"))
                .andExpect(jsonPath("$.espacio.codigo").value("A-05"));

        when(reservaRepository.findByUsuarioOrderByHoraInicioDesc(cliente)).thenReturn(List.of(reserva));
        mockMvc.perform(get("/api/reservas").session(userSession).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(20));

        when(reservaRepository.findByIdAndUsuario(20, cliente)).thenReturn(Optional.of(reserva));
        mockMvc.perform(get("/api/reservas/20").session(userSession).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("RES-12345678"));

        LocalDateTime extendedEnd = LocalDateTime.of(2030, 1, 1, 12, 0);
        when(parqueaderoService.extenderReserva(any(Usuarios.class), eq(20), any(LocalDateTime.class)))
                .thenAnswer(invocation -> {
                    reserva.setHoraFinEstimada(invocation.getArgument(2));
                    return reserva;
                });
        mockMvc.perform(put("/api/reservas/20").session(userSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"horaFin\":\"2030-01-01T12:00:00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horaFinEstimada").value("2030-01-01T12:00:00"));

        doAnswer(invocation -> {
            reserva.setEstado("cancelada");
            return null;
        }).when(parqueaderoService).cancelarReserva(any(Usuarios.class), eq(20));
        mockMvc.perform(delete("/api/reservas/20").session(userSession)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("cancelada"));

        verify(parqueaderoService).reservarEspacio(any(Usuarios.class), eq(10), eq(5),
                any(LocalDateTime.class), any(LocalDateTime.class));
        verify(parqueaderoService).extenderReserva(any(Usuarios.class), eq(20), any(LocalDateTime.class));
        verify(parqueaderoService).cancelarReserva(any(Usuarios.class), eq(20));
    }

        @Test
        void reservasListStillLoadsWhenVehicleRecordIsMissing() throws Exception {
                reserva.setVehiculo(null);
                when(reservaRepository.findByUsuarioOrderByHoraInicioDesc(cliente)).thenReturn(List.of(reserva));

                mockMvc.perform(get("/api/reservas").session(userSession).accept(MediaType.APPLICATION_JSON))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$[0].codigo").value("RES-12345678"))
                                .andExpect(jsonPath("$[0].vehiculo").value(nullValue()))
                                .andExpect(jsonPath("$[0].espacio.codigo").value("A-05"));
        }

        @Test
        void reservasApiReturnsBadRequestWhenEndIsBeforeStart() throws Exception {
                String message = "La hora final debe ser posterior a la hora de inicio.";
                when(parqueaderoService.reservarEspacio(any(Usuarios.class), eq(10), eq(5),
                                any(LocalDateTime.class), any(LocalDateTime.class)))
                                .thenThrow(new IllegalArgumentException(message));

                mockMvc.perform(post("/api/reservas").session(userSession)
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .accept(MediaType.APPLICATION_JSON)
                                                .content("{\"vehiculoId\":10,\"puestoId\":5,"
                                                                + "\"horaInicio\":\"2030-01-01T11:00:00\","
                                                                + "\"horaFin\":\"2030-01-01T10:00:00\"}"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.codigo").value(400))
                                .andExpect(jsonPath("$.mensaje").value(message));
        }

    @Test
    void reservasApiRejectsMissingSessionAndInvalidBodies() throws Exception {
        mockMvc.perform(get("/api/reservas").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value(401));

        mockMvc.perform(post("/api/reservas").session(userSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehiculoId\":10,\"puestoId\":5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(400));
    }

        @Test
        void anonymousPostToReservasReturnsJsonUnauthorized() throws Exception {
                mockMvc.perform(post("/api/reservas")
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .accept(MediaType.APPLICATION_JSON)
                                                .content("{\"vehiculoId\":10,\"puestoId\":5,"
                                                                + "\"horaInicio\":\"2030-01-01T10:00:00\","
                                                                + "\"horaFin\":\"2030-01-01T11:00:00\"}"))
                                .andExpect(status().isUnauthorized())
                                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                                .andExpect(jsonPath("$.mensaje").value("Autenticación requerida."))
                                .andExpect(jsonPath("$.codigo").value(401));

                verifyNoInteractions(parqueaderoService, reservaRepository);
        }

    @Test
    void reservasApiReturnsNotFoundForMissingOrForeignReservations() throws Exception {
        when(reservaRepository.findByIdAndUsuario(anyInt(), any(Usuarios.class))).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/reservas/999").session(userSession)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value(404));
        mockMvc.perform(get("/api/reservas/20").session(userSession)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value(404));
    }
}
