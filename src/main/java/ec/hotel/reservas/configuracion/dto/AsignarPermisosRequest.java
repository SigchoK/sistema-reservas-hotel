package ec.hotel.reservas.configuracion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AsignarPermisosRequest(
        @NotNull(message = "La lista de permisos es obligatoria")
        List<@NotBlank(message = "El código de permiso no puede estar vacío") String> permisos
) {
}