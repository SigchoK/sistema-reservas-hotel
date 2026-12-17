package ec.hotel.reservas.habitaciones.service;

import ec.hotel.reservas.clientes.model.Cliente;
import ec.hotel.reservas.clientes.repository.ClienteRepository;
import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.habitaciones.dto.HuespedRequest;
import ec.hotel.reservas.habitaciones.dto.ReservaDetalleResponse;
import ec.hotel.reservas.habitaciones.dto.ReservaHuespedesRequest;
import ec.hotel.reservas.habitaciones.dto.ReservaRequest;
import ec.hotel.reservas.habitaciones.dto.ReservaResponse;
import ec.hotel.reservas.habitaciones.dto.ReservaUpdateRequest;
import ec.hotel.reservas.habitaciones.model.AccionReserva;
import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.model.Habitacion;
import ec.hotel.reservas.habitaciones.model.Huesped;
import ec.hotel.reservas.habitaciones.model.Reserva;
import ec.hotel.reservas.habitaciones.repository.HabitacionRepository;
import ec.hotel.reservas.habitaciones.repository.ReservaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservaServiceImplTest {

    /** "Hoy" fijo para las pruebas: 2026-12-16. */
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-16T15:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate ENTRADA = LocalDate.of(2026, 12, 20);
    private static final LocalDate SALIDA = LocalDate.of(2026, 12, 23);

    @Mock
    private ReservaRepository reservaRepository;
    @Mock
    private HabitacionRepository habitacionRepository;
    @Mock
    private ClienteRepository clienteRepository;
    @Mock
    private HuespedService huespedService;
    @Mock
    private HistorialReservaService historialReservaService;

    private ReservaServiceImpl reservaService;

    @BeforeEach
    void setUp() {
        reservaService = new ReservaServiceImpl(reservaRepository, habitacionRepository, clienteRepository,
                huespedService, historialReservaService, RELOJ);
    }

    private static Habitacion habitacion(EstadoHabitacion estado) {
        return Habitacion.builder().id(8L).codigo("H-101").tipo("Doble").capacidad(2)
                .tarifa(new BigDecimal("80.00")).estado(estado).build();
    }

    private static Cliente cliente() {
        return Cliente.builder().id(15L).tipoDocumento("CEDULA").numeroDocumento("0102030405")
                .nombres("Ana").apellidos("Pérez").build();
    }

    private static Reserva reserva(EstadoReserva estado) {
        return Reserva.builder().id(25L).cliente(cliente()).habitacion(habitacion(EstadoHabitacion.OPERATIVA))
                .fechaEntrada(ENTRADA).fechaSalida(SALIDA).cantidadHuespedes(2)
                .tarifaPactada(new BigDecimal("80.00")).estado(estado).build();
    }

    private static ReservaRequest request(LocalDate entrada, LocalDate salida, int cantidad) {
        return new ReservaRequest(15L, 8L, entrada, salida, cantidad);
    }

    private void guardarDevuelveArgumento() {
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> {
            Reserva r = inv.getArgument(0);
            if (r.getId() == null) {
                r.setId(25L);
            }
            return r;
        });
    }

    @Nested
    @DisplayName("registrar")
    class Registrar {

        @Test
        @DisplayName("POST /reservas registra CONFIRMADA con la tarifa de la habitación y deja historial")
        void registraConfirmada() {
            when(habitacionRepository.findConBloqueoById(8L)).thenReturn(Optional.of(habitacion(EstadoHabitacion.OPERATIVA)));
            when(reservaRepository.existeSolapamiento(eq(8L), eq(EstadoReserva.OCUPAN_HABITACION), eq(ENTRADA), eq(SALIDA), isNull()))
                    .thenReturn(false);
            when(clienteRepository.findById(15L)).thenReturn(Optional.of(cliente()));
            guardarDevuelveArgumento();

            ReservaResponse respuesta = reservaService.registrarConfirmada(request(ENTRADA, SALIDA, 2));

            assertThat(respuesta.estado()).isEqualTo(EstadoReserva.CONFIRMADA);
            assertThat(respuesta.tarifaPactada()).isEqualByComparingTo("80.00");
            assertThat(respuesta.clienteId()).isEqualTo(15L);
            verify(historialReservaService).registrar(any(Reserva.class), eq(AccionReserva.CREACION), anyMap());
        }

        @Test
        @DisplayName("lanza ConflictException (409) si hay una reserva que se cruza")
        void rechazaSolapamiento() {
            when(habitacionRepository.findConBloqueoById(8L)).thenReturn(Optional.of(habitacion(EstadoHabitacion.OPERATIVA)));
            when(reservaRepository.existeSolapamiento(eq(8L), any(), eq(ENTRADA), eq(SALIDA), isNull())).thenReturn(true);

            assertThatThrownBy(() -> reservaService.registrarConfirmada(request(ENTRADA, SALIDA, 2)))
                    .isInstanceOf(ConflictException.class)
                    .hasMessageContaining("no está disponible");
            verify(reservaRepository, never()).save(any());
            verifyNoInteractions(historialReservaService);
        }

        @Test
        @DisplayName("lanza BusinessException (422) si la salida no es posterior a la entrada")
        void rechazaFechas() {
            when(habitacionRepository.findConBloqueoById(8L)).thenReturn(Optional.of(habitacion(EstadoHabitacion.OPERATIVA)));

            assertThatThrownBy(() -> reservaService.registrarConfirmada(request(ENTRADA, ENTRADA, 2)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("posterior");
        }

        @Test
        @DisplayName("lanza BusinessException (422) si la entrada es anterior a hoy")
        void rechazaFechaPasada() {
            when(habitacionRepository.findConBloqueoById(8L)).thenReturn(Optional.of(habitacion(EstadoHabitacion.OPERATIVA)));

            assertThatThrownBy(() -> reservaService.registrarConfirmada(
                    request(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12), 2)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("anterior a la fecha actual");
        }

        @Test
        @DisplayName("lanza BusinessException (422) si los huéspedes superan la capacidad")
        void rechazaCapacidad() {
            when(habitacionRepository.findConBloqueoById(8L)).thenReturn(Optional.of(habitacion(EstadoHabitacion.OPERATIVA)));

            assertThatThrownBy(() -> reservaService.registrarConfirmada(request(ENTRADA, SALIDA, 3)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("capacidad");
        }

        @Test
        @DisplayName("lanza BusinessException (422) si la habitación está FUERA_DE_SERVICIO")
        void rechazaHabitacionNoOperativa() {
            when(habitacionRepository.findById(8L)).thenReturn(Optional.of(habitacion(EstadoHabitacion.FUERA_DE_SERVICIO)));

            assertThatThrownBy(() -> reservaService.registrarPendiente(request(ENTRADA, SALIDA, 2)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("no está operativa");
        }

        @Test
        @DisplayName("lanza ResourceNotFoundException (404) si el cliente no existe")
        void rechazaClienteInexistente() {
            when(habitacionRepository.findById(8L)).thenReturn(Optional.of(habitacion(EstadoHabitacion.OPERATIVA)));
            when(clienteRepository.findById(15L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> reservaService.registrarPendiente(request(ENTRADA, SALIDA, 2)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("POST /reservas/pendientes registra PENDIENTE sin verificar solapamiento")
        void registraPendiente() {
            when(habitacionRepository.findById(8L)).thenReturn(Optional.of(habitacion(EstadoHabitacion.OPERATIVA)));
            when(clienteRepository.findById(15L)).thenReturn(Optional.of(cliente()));
            guardarDevuelveArgumento();

            ReservaResponse respuesta = reservaService.registrarPendiente(request(ENTRADA, SALIDA, 1));

            assertThat(respuesta.estado()).isEqualTo(EstadoReserva.PENDIENTE);
            verify(reservaRepository, never()).existeSolapamiento(any(), any(), any(), any(), any());
        }
    }

    @Nested
    @DisplayName("ciclo de vida")
    class CicloDeVida {

        @Test
        @DisplayName("confirmar verifica el cruce excluyendo la propia reserva")
        void confirma() {
            when(reservaRepository.findById(25L)).thenReturn(Optional.of(reserva(EstadoReserva.PENDIENTE)));
            when(habitacionRepository.findConBloqueoById(8L)).thenReturn(Optional.of(habitacion(EstadoHabitacion.OPERATIVA)));
            when(reservaRepository.existeSolapamiento(8L, EstadoReserva.OCUPAN_HABITACION, ENTRADA, SALIDA, 25L))
                    .thenReturn(false);
            guardarDevuelveArgumento();

            ReservaResponse respuesta = reservaService.confirmar(25L);

            assertThat(respuesta.estado()).isEqualTo(EstadoReserva.CONFIRMADA);
            verify(historialReservaService).registrar(any(Reserva.class), eq(AccionReserva.CONFIRMACION),
                    eq(Map.of("estadoAnterior", "PENDIENTE", "estadoNuevo", "CONFIRMADA")));
        }

        @Test
        @DisplayName("confirmar lanza ConflictException (409) si otra reserva ocupa el período")
        void confirmarConCruce() {
            when(reservaRepository.findById(25L)).thenReturn(Optional.of(reserva(EstadoReserva.PENDIENTE)));
            when(habitacionRepository.findConBloqueoById(8L)).thenReturn(Optional.of(habitacion(EstadoHabitacion.OPERATIVA)));
            when(reservaRepository.existeSolapamiento(8L, EstadoReserva.OCUPAN_HABITACION, ENTRADA, SALIDA, 25L))
                    .thenReturn(true);

            assertThatThrownBy(() -> reservaService.confirmar(25L)).isInstanceOf(ConflictException.class);
            verify(reservaRepository, never()).save(any());
        }

        @Test
        @DisplayName("confirmar una reserva ya CONFIRMADA lanza ConflictException (409)")
        void confirmarEstadoInvalido() {
            when(reservaRepository.findById(25L)).thenReturn(Optional.of(reserva(EstadoReserva.CONFIRMADA)));

            assertThatThrownBy(() -> reservaService.confirmar(25L)).isInstanceOf(ConflictException.class);
        }

        @Test
        @DisplayName("cancelar registra el estado anterior en el historial")
        void cancela() {
            when(reservaRepository.findById(25L)).thenReturn(Optional.of(reserva(EstadoReserva.CONFIRMADA)));
            guardarDevuelveArgumento();

            ReservaResponse respuesta = reservaService.cancelar(25L);

            assertThat(respuesta.estado()).isEqualTo(EstadoReserva.CANCELADA);
            verify(historialReservaService).registrar(any(Reserva.class), eq(AccionReserva.CANCELACION),
                    eq(Map.of("estadoAnterior", "CONFIRMADA", "estadoNuevo", "CANCELADA")));
        }

        @Test
        @DisplayName("cancelar una reserva EN_CURSO lanza ConflictException (409)")
        void cancelarEnCurso() {
            when(reservaRepository.findById(25L)).thenReturn(Optional.of(reserva(EstadoReserva.EN_CURSO)));

            assertThatThrownBy(() -> reservaService.cancelar(25L)).isInstanceOf(ConflictException.class);
            verifyNoInteractions(historialReservaService);
        }

        @Test
        @DisplayName("registrarEntrada sin huéspedes asociados lanza BusinessException (422)")
        void entradaSinHuespedes() {
            Reserva reserva = reserva(EstadoReserva.CONFIRMADA);
            reserva.setFechaEntrada(LocalDate.of(2026, 12, 16));
            when(reservaRepository.findDetalleById(25L)).thenReturn(Optional.of(reserva));

            assertThatThrownBy(() -> reservaService.registrarEntrada(25L))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("huéspedes");
        }
    }

    @Nested
    @DisplayName("actualizar")
    class Actualizar {

        @Test
        @DisplayName("una reserva CONFIRMADA verifica el cruce excluyéndose y recalcula la tarifa")
        void actualizaConfirmada() {
            Reserva existente = reserva(EstadoReserva.CONFIRMADA);
            Habitacion suite = Habitacion.builder().id(9L).codigo("H-201").tipo("Suite").capacidad(4)
                    .tarifa(new BigDecimal("150.00")).estado(EstadoHabitacion.OPERATIVA).build();
            when(reservaRepository.findById(25L)).thenReturn(Optional.of(existente));
            when(habitacionRepository.findConBloqueoById(9L)).thenReturn(Optional.of(suite));
            when(reservaRepository.existeSolapamiento(9L, EstadoReserva.OCUPAN_HABITACION, ENTRADA, SALIDA, 25L))
                    .thenReturn(false);
            guardarDevuelveArgumento();

            ReservaResponse respuesta = reservaService.actualizar(25L, new ReservaUpdateRequest(9L, ENTRADA, SALIDA, 3));

            assertThat(respuesta.habitacionId()).isEqualTo(9L);
            assertThat(respuesta.tarifaPactada()).isEqualByComparingTo("150.00");
            verify(historialReservaService).registrar(any(Reserva.class), eq(AccionReserva.MODIFICACION), anyMap());
        }

        @Test
        @DisplayName("una reserva FINALIZADA no se puede modificar (409)")
        void rechazaFinalizada() {
            when(reservaRepository.findById(25L)).thenReturn(Optional.of(reserva(EstadoReserva.FINALIZADA)));

            assertThatThrownBy(() -> reservaService.actualizar(25L, new ReservaUpdateRequest(8L, ENTRADA, SALIDA, 2)))
                    .isInstanceOf(ConflictException.class);
            verifyNoInteractions(habitacionRepository);
        }
    }

    @Nested
    @DisplayName("huéspedes")
    class Huespedes {

        private Huesped huesped(Long id, String numero) {
            return Huesped.builder().id(id).tipoDocumento("CEDULA").numeroDocumento(numero)
                    .nombres("N").apellidos("A").build();
        }

        @Test
        @DisplayName("asocia los huéspedes y registra el historial")
        void asocia() {
            HuespedRequest h1 = new HuespedRequest("CEDULA", "0101", "Ana", "Pérez");
            HuespedRequest h2 = new HuespedRequest("CEDULA", "0202", "Luis", "Mora");
            when(reservaRepository.findDetalleById(25L)).thenReturn(Optional.of(reserva(EstadoReserva.CONFIRMADA)));
            when(huespedService.obtenerORegistrar(h1)).thenReturn(huesped(1L, "0101"));
            when(huespedService.obtenerORegistrar(h2)).thenReturn(huesped(2L, "0202"));
            guardarDevuelveArgumento();

            ReservaDetalleResponse respuesta =
                    reservaService.actualizarHuespedes(25L, new ReservaHuespedesRequest(List.of(h1, h2)));

            assertThat(respuesta.huespedes()).extracting(h -> h.huespedId()).containsExactly(1L, 2L);
            ArgumentCaptor<Map<String, Object>> detalle = ArgumentCaptor.captor();
            verify(historialReservaService).registrar(any(Reserva.class), eq(AccionReserva.ACTUALIZACION_HUESPEDES),
                    detalle.capture());
            assertThat(detalle.getValue()).containsEntry("huespedIds", List.of(1L, 2L));
        }

        @Test
        @DisplayName("lanza BusinessException (422) si se envían más huéspedes que los reservados")
        void rechazaExceso() {
            Reserva reserva = reserva(EstadoReserva.CONFIRMADA);
            reserva.setCantidadHuespedes(1);
            HuespedRequest h1 = new HuespedRequest("CEDULA", "0101", "Ana", "Pérez");
            HuespedRequest h2 = new HuespedRequest("CEDULA", "0202", "Luis", "Mora");
            when(reservaRepository.findDetalleById(25L)).thenReturn(Optional.of(reserva));
            when(huespedService.obtenerORegistrar(h1)).thenReturn(huesped(1L, "0101"));
            when(huespedService.obtenerORegistrar(h2)).thenReturn(huesped(2L, "0202"));

            assertThatThrownBy(() -> reservaService.actualizarHuespedes(25L, new ReservaHuespedesRequest(List.of(h1, h2))))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("admite 1");
            verify(reservaRepository, never()).save(any());
        }
    }

    @Test
    @DisplayName("consultarHistorial lanza ResourceNotFoundException (404) si la reserva no existe")
    void historialReservaInexistente() {
        when(reservaRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> reservaService.consultarHistorial(99L, null))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(historialReservaService);
    }
}
