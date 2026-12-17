package ec.hotel.reservas.facturacion.dto;

import ec.hotel.reservas.facturacion.model.MetodoPago;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PagoResponse(
        Long id,
        Long facturaId,
        BigDecimal monto,
        MetodoPago metodo,
        OffsetDateTime fechaHora
) {
}
