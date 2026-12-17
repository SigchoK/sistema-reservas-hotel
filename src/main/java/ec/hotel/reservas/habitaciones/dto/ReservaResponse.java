package ec.hotel.reservas.habitaciones.dto;

import ec.hotel.reservas.habitaciones.model.EstadoReserva;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReservaResponse(
        Long id,
        Long clienteId,
        Long habitacionId,
        LocalDate fechaEntrada,
        LocalDate fechaSalida,
        Integer cantidadHuespedes,
        BigDecimal tarifaPactada,
        EstadoReserva estado
) {
}
