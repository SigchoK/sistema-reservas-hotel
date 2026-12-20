package ec.hotel.reservas.habitaciones.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HabitacionTest {

    @Test
    void nuevaHabitacionEsOperativaPorDefecto() {
        assertThat(Habitacion.builder().build().estaOperativa()).isTrue();
    }

    @Test
    void habitacionFueraDeServicioNoEstaOperativa() {
        Habitacion habitacion = Habitacion.builder().estado(EstadoHabitacion.FUERA_DE_SERVICIO).build();
        assertThat(habitacion.estaOperativa()).isFalse();
    }
}
