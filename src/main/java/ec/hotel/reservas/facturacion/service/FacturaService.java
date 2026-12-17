package ec.hotel.reservas.facturacion.service;

import ec.hotel.reservas.facturacion.dto.FacturaDetalleResponse;
import ec.hotel.reservas.facturacion.dto.FacturaRequest;
import ec.hotel.reservas.facturacion.dto.FacturaResponse;
import ec.hotel.reservas.facturacion.model.EstadoFactura;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface FacturaService {

    Page<FacturaResponse> listar(EstadoFactura estado, LocalDate desde, LocalDate hasta, Pageable pageable);

    FacturaDetalleResponse obtenerPorId(Long id);

    /** Emite la factura de una reserva calculando noches × tarifa pactada, impuesto y total. */
    FacturaDetalleResponse emitir(FacturaRequest request);
}
