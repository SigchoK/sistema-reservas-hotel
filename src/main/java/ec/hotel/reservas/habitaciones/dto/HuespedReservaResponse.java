package ec.hotel.reservas.habitaciones.dto;

import java.time.OffsetDateTime;

public record HuespedReservaResponse(
        Long huespedId,
        String tipoDocumento,
        String numeroDocumento,
        String nombres,
        String apellidos,
        OffsetDateTime ingresoReal,
        OffsetDateTime salidaReal
) {
}
