package ec.hotel.reservas.habitaciones.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

/** Datos modificables de una reserva. El cliente no cambia y la tarifa la recalcula el backend. */
public record ReservaUpdateRequest(

        @NotNull(message = "La habitación es obligatoria")
        Long habitacionId,

        @NotNull(message = "La fecha de entrada es obligatoria")
        LocalDate fechaEntrada,

        @NotNull(message = "La fecha de salida es obligatoria")
        LocalDate fechaSalida,

        @NotNull(message = "La cantidad de huéspedes es obligatoria")
        @Positive(message = "La cantidad de huéspedes debe ser mayor a 0")
        Integer cantidadHuespedes
) {
}
