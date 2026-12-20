package ec.hotel.reservas.habitaciones.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

/** La tarifa pactada no se recibe: la asigna el backend desde la tarifa de la habitación. */
public record ReservaRequest(

        @NotNull(message = "El cliente es obligatorio")
        Long clienteId,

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
