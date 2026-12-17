package ec.hotel.reservas.facturacion.dto;

import ec.hotel.reservas.facturacion.model.MetodoPago;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * Datos de registro de un pago. {@code cuentaId} es la cuenta de ACTIVO (Caja o Bancos) donde ingresa el dinero.
 */
public record PagoRequest(
        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto debe ser mayor a 0")
        @Digits(integer = 10, fraction = 2, message = "El monto admite hasta 10 enteros y 2 decimales")
        BigDecimal monto,

        @NotNull(message = "El método de pago es obligatorio")
        MetodoPago metodo,

        @NotNull(message = "La cuenta contable es obligatoria")
        Long cuentaId
) {
}
