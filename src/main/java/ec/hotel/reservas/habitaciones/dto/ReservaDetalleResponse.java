package ec.hotel.reservas.habitaciones.dto;

import ec.hotel.reservas.habitaciones.model.EstadoReserva;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Reserva con sus huéspedes asociados (se usa en consultas individuales, no en listados). */
public record ReservaDetalleResponse(
        Long id,
        Long clienteId,
        Long habitacionId,
        LocalDate fechaEntrada,
        LocalDate fechaSalida,
        Integer cantidadHuespedes,
        BigDecimal tarifaPactada,
        EstadoReserva estado,
        List<HuespedReservaResponse> huespedes
) {
}
