package ec.hotel.reservas.configuracion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PerfilRequest(
        @NotBlank(message = "El nombre del perfil es obligatorio")
        @Size(max = 60, message = "El nombre del perfil no puede superar los 60 caracteres")
        String nombre
) {
}