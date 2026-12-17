package ec.hotel.reservas.facturacion.service;

import ec.hotel.reservas.facturacion.dto.PagoRequest;
import ec.hotel.reservas.facturacion.dto.PagoResponse;
import ec.hotel.reservas.facturacion.dto.RegistroPagoResponse;

import java.util.List;

public interface PagoService {

    List<PagoResponse> listarPorFactura(Long facturaId);

    /**
     * Registra un pago en una sola transacción: bloquea la factura, valida el monto contra el saldo,
     * guarda el pago, genera el ingreso y su asiento contable, y actualiza el estado de la factura.
     */
    RegistroPagoResponse registrar(Long facturaId, PagoRequest request);
}
