package ec.hotel.reservas.habitaciones;

import ec.hotel.reservas.clientes.model.Cliente;
import ec.hotel.reservas.clientes.repository.ClienteRepository;
import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.habitaciones.dto.HabitacionResponse;
import ec.hotel.reservas.habitaciones.dto.HistorialReservaResponse;
import ec.hotel.reservas.habitaciones.dto.HuespedRequest;
import ec.hotel.reservas.habitaciones.dto.ReservaDetalleResponse;
import ec.hotel.reservas.habitaciones.dto.ReservaHuespedesRequest;
import ec.hotel.reservas.habitaciones.dto.ReservaRequest;
import ec.hotel.reservas.habitaciones.dto.ReservaResponse;
import ec.hotel.reservas.habitaciones.model.AccionReserva;
import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.model.Habitacion;
import ec.hotel.reservas.habitaciones.repository.HabitacionRepository;
import ec.hotel.reservas.habitaciones.service.HabitacionService;
import ec.hotel.reservas.habitaciones.service.ReservaService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Verifica contra H2 las consultas de solapamiento y disponibilidad, el JSON del historial y el flujo completo. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ReservaFlujoIntegrationTest {

    @Autowired
    private ReservaService reservaService;
    @Autowired
    private HabitacionService habitacionService;
    @Autowired
    private HabitacionRepository habitacionRepository;
    @Autowired
    private ClienteRepository clienteRepository;
    @Autowired
    private EntityManager entityManager;

    private Long clienteId;
    private Long habitacionId;
    private LocalDate entrada;
    private LocalDate salida;

    @BeforeEach
    void setUp() {
        clienteId = clienteRepository.save(Cliente.builder().tipoDocumento("CEDULA").numeroDocumento("0999999999")
                .nombres("Ana").apellidos("Pérez").build()).getId();
        habitacionId = habitacionRepository.save(Habitacion.builder().codigo("IT-101").tipo("Doble").capacidad(2)
                .tarifa(new BigDecimal("80.00")).estado(EstadoHabitacion.OPERATIVA).build()).getId();
        entrada = LocalDate.now().plusDays(10);
        salida = entrada.plusDays(3);
    }

    private boolean habitacionDisponible(LocalDate desde, LocalDate hasta) {
        Page<HabitacionResponse> disponibles =
                habitacionService.consultarDisponibilidad(desde, hasta, PageRequest.of(0, 100, Sort.by("id")));
        return disponibles.getContent().stream().anyMatch(h -> h.id().equals(habitacionId));
    }

    @Test
    @DisplayName("una reserva confirmada bloquea el período, pero permite entrar el día de salida")
    void solapamientoYDisponibilidad() {
        assertThat(habitacionDisponible(entrada, salida)).isTrue();

        reservaService.registrarConfirmada(new ReservaRequest(clienteId, habitacionId, entrada, salida, 2));

        assertThat(habitacionDisponible(entrada.plusDays(1), salida.plusDays(1))).isFalse();
        assertThat(habitacionDisponible(salida, salida.plusDays(2))).isTrue();
        assertThatThrownBy(() -> reservaService.registrarConfirmada(
                new ReservaRequest(clienteId, habitacionId, entrada.plusDays(1), salida.plusDays(1), 1)))
                .isInstanceOf(ConflictException.class);
        assertThat(reservaService.registrarConfirmada(
                new ReservaRequest(clienteId, habitacionId, salida, salida.plusDays(2), 1)).estado())
                .isEqualTo(EstadoReserva.CONFIRMADA);
    }

    @Test
    @DisplayName("una reserva pendiente o cancelada no bloquea la disponibilidad")
    void pendienteYCanceladaNoBloquean() {
        ReservaResponse pendiente =
                reservaService.registrarPendiente(new ReservaRequest(clienteId, habitacionId, entrada, salida, 2));
        assertThat(habitacionDisponible(entrada, salida)).isTrue();

        reservaService.confirmar(pendiente.id());
        assertThat(habitacionDisponible(entrada, salida)).isFalse();

        reservaService.cancelar(pendiente.id());
        assertThat(habitacionDisponible(entrada, salida)).isTrue();
    }

    @Test
    @DisplayName("los huéspedes se asocian y el historial se persiste con su detalle JSON")
    void huespedesEHistorial() {
        ReservaResponse reserva =
                reservaService.registrarConfirmada(new ReservaRequest(clienteId, habitacionId, entrada, salida, 2));
        reservaService.actualizarHuespedes(reserva.id(), new ReservaHuespedesRequest(List.of(
                new HuespedRequest("cedula", " 0101010101 ", "Ana", "Pérez"),
                new HuespedRequest("PASAPORTE", "X123", "John", "Smith"))));

        entityManager.flush();
        entityManager.clear();

        ReservaDetalleResponse detalle = reservaService.obtenerPorId(reserva.id());
        assertThat(detalle.huespedes()).hasSize(2);
        assertThat(detalle.huespedes()).extracting(h -> h.numeroDocumento()).contains("0101010101");

        List<HistorialReservaResponse> historial =
                reservaService.consultarHistorial(reserva.id(), PageRequest.of(0, 20, Sort.by("fechaHora", "id"))).getContent();
        assertThat(historial).extracting(HistorialReservaResponse::accion)
                .containsExactly(AccionReserva.CREACION, AccionReserva.ACTUALIZACION_HUESPEDES);
        assertThat(historial.get(0).nombreUsuario()).isEqualTo("admin");
        assertThat(historial.get(0).detalle())
                .containsEntry("estado", "CONFIRMADA")
                .containsEntry("tarifaPactada", "80.00");
    }
}
