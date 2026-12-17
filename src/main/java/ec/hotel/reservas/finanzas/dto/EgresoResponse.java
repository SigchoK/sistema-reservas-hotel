package ec.hotel.reservas.finanzas.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EgresoResponse(
        Long id,
        String concepto,
        BigDecimal monto,
        LocalDate fecha,
        Long cuentaId,
        String cuentaCodigo,
        String cuentaNombre,
        Long asientoId
) {
}
