package ec.hotel.reservas.facturacion.service;

import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.facturacion.dto.PagoRequest;
import ec.hotel.reservas.facturacion.dto.PagoResponse;
import ec.hotel.reservas.facturacion.dto.RegistroPagoResponse;
import ec.hotel.reservas.facturacion.model.Factura;
import ec.hotel.reservas.facturacion.model.Pago;
import ec.hotel.reservas.facturacion.repository.FacturaRepository;
import ec.hotel.reservas.facturacion.repository.PagoRepository;
import ec.hotel.reservas.finanzas.dto.IngresoResponse;
import ec.hotel.reservas.finanzas.service.FinanzasService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PagoServiceImpl implements PagoService {

    private final FacturaRepository facturaRepository;
    private final PagoRepository pagoRepository;
    private final FinanzasService finanzasService;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<PagoResponse> listarPorFactura(Long facturaId) {
        if (!facturaRepository.existsById(facturaId)) {
            throw new ResourceNotFoundException("Factura no encontrada con id: " + facturaId);
        }
        return pagoRepository.findByFacturaIdOrderByFechaHoraAscIdAsc(facturaId).stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Cualquier excepción en los pasos 2 a 5 revierte toda la transacción:
     * no quedan pagos, ingresos ni asientos huérfanos.
     */
    @Override
    @Transactional
    public RegistroPagoResponse registrar(Long facturaId, PagoRequest request) {
        // 1. Bloquear la factura (SELECT ... FOR UPDATE) para calcular el saldo sin carreras.
        Factura factura = facturaRepository.findConBloqueoById(facturaId)
                .orElseThrow(() -> new ResourceNotFoundException("Factura no encontrada con id: " + facturaId));

        // 2. Validar monto > 0 y monto <= saldo pendiente.
        factura.validarMontoPago(request.monto());

        // 3. Guardar el pago.
        OffsetDateTime fechaHora = OffsetDateTime.now(clock);
        Pago pago = pagoRepository.save(Pago.builder()
                .factura(factura)
                .monto(request.monto())
                .metodo(request.metodo())
                .fechaHora(fechaHora)
                .build());

        // 4. Validar cuentas y generar el asiento contable cuadrado + ingreso.
        IngresoResponse ingreso = finanzasService.registrarIngresoPorPago(
                pago.getId(),
                pago.getMonto(),
                request.cuentaId(),
                fechaHora.toLocalDate(),
                "Pago factura " + factura.getNumero() + " (" + request.metodo() + ")"
        );

        // 5. Actualizar el estado de la factura según el saldo restante.
        factura.aplicarPago(pago);
        facturaRepository.save(factura);

        return new RegistroPagoResponse(
                toResponse(pago),
                ingreso.id(),
                ingreso.asientoId(),
                factura.calcularSaldo(),
                factura.getEstado()
        );
    }

    private PagoResponse toResponse(Pago pago) {
        return new PagoResponse(
                pago.getId(),
                pago.getFactura().getId(),
                pago.getMonto(),
                pago.getMetodo(),
                pago.getFechaHora()
        );
    }
}
