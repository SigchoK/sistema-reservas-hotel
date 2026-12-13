package ec.hotel.reservas.configuracion.dto;

import java.util.List;

public record PerfilResponse(
        Long id,
        String nombre,
        List<String> permisos
) {
}