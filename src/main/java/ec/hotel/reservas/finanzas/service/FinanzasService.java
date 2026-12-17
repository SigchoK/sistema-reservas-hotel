package ec.hotel.reservas.finanzas.service;

import ec.hotel.reservas.finanzas.dto.EgresoRequest;
import ec.hotel.reservas.finanzas.dto.EgresoResponse;
import ec.hotel.reservas.finanzas.dto.IngresoResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface FinanzasService {

    Page<IngresoResponse> listarIngresos(LocalDate desde, LocalDate hasta, Pageable pageable);

    Page<EgresoResponse> listarEgresos(LocalDate desde, LocalDate hasta, Pageable pageable);

    EgresoResponse registrarEgreso(EgresoRequest request);

    /**
     * API interna para facturación (Issue #8): la invoca {@code PagoService} dentro de su propia transacción,
     * de modo que el pago, el ingreso y el asiento contable se confirman o revierten juntos.
     * No se expone en ningún controlador: todo ingreso nace exclusivamente de un pago.
     *
     * @param pagoId   pago que origina el ingreso (único por ingreso)
     * @param monto    valor recibido, mayor a 0
     * @param cuentaId cuenta de ACTIVO donde ingresa el dinero (Caja, Bancos); se registra en el debe
     * @param fecha    fecha contable del ingreso
     * @param glosa    descripción del asiento; si viene vacía se genera una por defecto
     */
    IngresoResponse registrarIngresoPorPago(Long pagoId, BigDecimal monto, Long cuentaId, LocalDate fecha, String glosa);
}
