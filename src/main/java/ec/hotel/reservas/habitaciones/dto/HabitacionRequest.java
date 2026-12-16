package ec.hotel.reservas.habitaciones.dto;

import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Datos de registro/actualización de una habitación.
 * Si {@code estado} no se envía: al crear se asume OPERATIVA y al actualizar se conserva el actual.
 */
public record HabitacionRequest(
        @NotBlank(message = "El código de la habitación es obligatorio")
        @Size(max = 20, message = "El código no puede superar los 20 caracteres")
        String codigo,

        @NotBlank(message = "El tipo de habitación es obligatorio")
        @Size(max = 50, message = "El tipo no puede superar los 50 caracteres")
        String tipo,

        @NotNull(message = "La capacidad es obligatoria")
        @Positive(message = "La capacidad debe ser mayor a 0")
        Integer capacidad,

        @NotNull(message = "La tarifa es obligatoria")
        @Positive(message = "La tarifa debe ser mayor a 0")
        @Digits(integer = 10, fraction = 2, message = "La tarifa admite hasta 10 enteros y 2 decimales")
        BigDecimal tarifa,

        EstadoHabitacion estado
) {
}
