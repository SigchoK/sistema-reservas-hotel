package ec.hotel.reservas.facturacion.dto;

import ec.hotel.reservas.facturacion.model.EstadoFactura;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record FacturaDetalleResponse(
        Long id,
        String numero,
        Long reservaId,
        Long clienteId,
        String clienteNombre,
        LocalDate fechaEmision,
        List<DetalleFacturaResponse> detalles,
        BigDecimal subtotal,
        BigDecimal impuesto,
        BigDecimal total,
        BigDecimal totalPagado,
        BigDecimal saldoPendiente,
        EstadoFactura estado
) {
}
