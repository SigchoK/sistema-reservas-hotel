package ec.hotel.reservas.finanzas.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Datos de registro de un egreso. {@code cuentaId} corresponde a una cuenta contable de tipo GASTO;
 * la contrapartida (Caja) la determina el sistema al generar el asiento contable.
 */
public record EgresoRequest(
        @NotBlank(message = "El concepto del egreso es obligatorio")
        @Size(max = 250, message = "El concepto no puede superar los 250 caracteres")
        String concepto,

        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto debe ser mayor a 0")
        @Digits(integer = 10, fraction = 2, message = "El monto admite hasta 10 enteros y 2 decimales")
        BigDecimal monto,

        @NotNull(message = "La fecha del egreso es obligatoria")
        LocalDate fecha,

        @NotNull(message = "La cuenta contable es obligatoria")
        Long cuentaId
) {
}
