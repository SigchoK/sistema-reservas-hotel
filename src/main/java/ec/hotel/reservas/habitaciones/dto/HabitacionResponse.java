package ec.hotel.reservas.habitaciones.dto;

import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;

import java.math.BigDecimal;

public record HabitacionResponse(
        Long id,
        String codigo,
        String tipo,
        Integer capacidad,
        BigDecimal tarifa,
        EstadoHabitacion estado
) {
}
