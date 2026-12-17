package ec.hotel.reservas.facturacion.dto;

import ec.hotel.reservas.facturacion.model.EstadoFactura;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FacturaResponse(
        Long id,
        String numero,
        Long reservaId,
        LocalDate fechaEmision,
        BigDecimal subtotal,
        BigDecimal impuesto,
        BigDecimal total,
        EstadoFactura estado
) {
}
