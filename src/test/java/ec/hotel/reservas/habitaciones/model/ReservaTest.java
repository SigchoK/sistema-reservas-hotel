package ec.hotel.reservas.habitaciones.model;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.exception.ConflictException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReservaTest {

    private static final LocalDate ENTRADA = LocalDate.of(2026, 12, 20);
    private static final OffsetDateTime DIA_DE_ENTRADA = OffsetDateTime.of(2026, 12, 20, 15, 0, 0, 0, ZoneOffset.UTC);

    private static Reserva reserva(EstadoReserva estado) {
        return Reserva.builder()
                .id(1L)
                .fechaEntrada(ENTRADA)
                .fechaSalida(ENTRADA.plusDays(3))
                .cantidadHuespedes(2)
                .estado(estado)
                .build();
    }

    private static Huesped huesped(Long id) {
        return Huesped.builder().id(id).tipoDocumento("CEDULA").numeroDocumento("010" + id)
                .nombres("Nombre").apellidos("Apellido").build();
    }

    @Test
    @DisplayName("confirmar pasa de PENDIENTE a CONFIRMADA y rechaza otros estados con 409")
    void confirmar() {
        Reserva pendiente = reserva(EstadoReserva.PENDIENTE);
        pendiente.confirmar();
        assertThat(pendiente.getEstado()).isEqualTo(EstadoReserva.CONFIRMADA);

        assertThatThrownBy(() -> reserva(EstadoReserva.CONFIRMADA).confirmar()).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("cancelar solo se permite desde PENDIENTE o CONFIRMADA")
    void cancelar() {
        Reserva confirmada = reserva(EstadoReserva.CONFIRMADA);
        confirmada.cancelar();
        assertThat(confirmada.getEstado()).isEqualTo(EstadoReserva.CANCELADA);

        assertThatThrownBy(() -> reserva(EstadoReserva.EN_CURSO).cancelar()).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> reserva(EstadoReserva.FINALIZADA).cancelar()).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("registrarEntrada exige huéspedes asociados (422)")
    void entradaSinHuespedes() {
        assertThatThrownBy(() -> reserva(EstadoReserva.CONFIRMADA).registrarEntrada(DIA_DE_ENTRADA))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("huéspedes");
    }

    @Test
    @DisplayName("registrarEntrada rechaza una fecha anterior a la entrada prevista (422)")
    void entradaAntesDeFecha() {
        Reserva reserva = reserva(EstadoReserva.CONFIRMADA);
        reserva.reemplazarHuespedes(List.of(huesped(1L)));

        assertThatThrownBy(() -> reserva.registrarEntrada(DIA_DE_ENTRADA.minusDays(1)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("registrarEntrada y registrarSalida anotan los momentos reales y avanzan el estado")
    void cicloEntradaSalida() {
        Reserva reserva = reserva(EstadoReserva.CONFIRMADA);
        reserva.reemplazarHuespedes(List.of(huesped(1L), huesped(2L)));

        reserva.registrarEntrada(DIA_DE_ENTRADA);
        assertThat(reserva.getEstado()).isEqualTo(EstadoReserva.EN_CURSO);
        assertThat(reserva.getHuespedes()).allSatisfy(h -> assertThat(h.getIngresoReal()).isEqualTo(DIA_DE_ENTRADA));

        OffsetDateTime salida = DIA_DE_ENTRADA.plusDays(3);
        reserva.registrarSalida(salida);
        assertThat(reserva.getEstado()).isEqualTo(EstadoReserva.FINALIZADA);
        assertThat(reserva.getHuespedes()).allSatisfy(h -> assertThat(h.getSalidaReal()).isEqualTo(salida));
    }

    @Test
    @DisplayName("registrarSalida exige estado EN_CURSO (409)")
    void salidaSinEntrada() {
        assertThatThrownBy(() -> reserva(EstadoReserva.CONFIRMADA).registrarSalida(DIA_DE_ENTRADA))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("reemplazarHuespedes conserva los que siguen, quita los ausentes y agrega los nuevos")
    void reemplazarHuespedes() {
        Reserva reserva = reserva(EstadoReserva.CONFIRMADA);
        reserva.reemplazarHuespedes(List.of(huesped(1L), huesped(2L)));
        ReservaHuesped original = reserva.getHuespedes().get(0);

        reserva.reemplazarHuespedes(List.of(huesped(1L), huesped(3L)));

        assertThat(reserva.getHuespedes())
                .extracting(rh -> rh.getHuesped().getId())
                .containsExactlyInAnyOrder(1L, 3L);
        assertThat(reserva.getHuespedes()).contains(original);
    }
}
