package ec.hotel.reservas.configuracion.dto;

import ec.hotel.reservas.configuracion.model.TipoCuenta;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CuentaContableRequest(
        @NotBlank(message = "El código de la cuenta es obligatorio")
        @Size(max = 30, message = "El código no puede superar los 30 caracteres")
        String codigo,

        @NotBlank(message = "El nombre de la cuenta es obligatorio")
        @Size(max = 150, message = "El nombre no puede superar los 150 caracteres")
        String nombre,

        @NotNull(message = "El tipo de cuenta es obligatorio")
        TipoCuenta tipo,

        Long cuentaPadreId,

        Boolean activa
) {
}