package ec.hotel.reservas.facturacion.dto;

import java.math.BigDecimal;

public record DetalleFacturaResponse(
        Long id,
        String descripcion,
        BigDecimal cantidad,
        BigDecimal precioUnitario,
        BigDecimal subtotal
) {
}
