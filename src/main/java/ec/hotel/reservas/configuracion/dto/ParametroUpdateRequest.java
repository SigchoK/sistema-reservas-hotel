package ec.hotel.reservas.configuracion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ParametroUpdateRequest(
        @NotBlank(message = "El valor del parámetro es obligatorio")
        @Size(max = 500, message = "El valor no puede superar los 500 caracteres")
        String valor
) {
}