package ec.hotel.reservas.facturacion.dto;

import ec.hotel.reservas.facturacion.model.EstadoFactura;

import java.math.BigDecimal;

/**
 * Resultado del registro de un pago: el pago, el ingreso y asiento contable generados y el estado de la factura.
 */
public record RegistroPagoResponse(
        PagoResponse pago,
        Long ingresoId,
        Long asientoId,
        BigDecimal saldoPendiente,
        EstadoFactura estadoFactura
) {
}
