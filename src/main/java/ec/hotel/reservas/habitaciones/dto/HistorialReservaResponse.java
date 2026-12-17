package ec.hotel.reservas.habitaciones.dto;

import ec.hotel.reservas.habitaciones.model.AccionReserva;

import java.time.OffsetDateTime;
import java.util.Map;

public record HistorialReservaResponse(
        Long id,
        Long reservaId,
        Long usuarioId,
        String nombreUsuario,
        AccionReserva accion,
        Map<String, Object> detalle,
        OffsetDateTime fechaHora
) {
}
