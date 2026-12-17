package ec.hotel.reservas.facturacion.repository;

import ec.hotel.reservas.facturacion.model.EstadoFactura;
import ec.hotel.reservas.facturacion.model.Factura;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

/**
 * Filtros dinámicos y combinables para el listado de facturas.
 */
public final class FacturaSpecifications {

    private static final String CAMPO_FECHA_EMISION = "fechaEmision";

    private FacturaSpecifications() {
    }

    public static Specification<Factura> conEstado(EstadoFactura estado) {
        return (root, query, cb) -> cb.equal(root.get("estado"), estado);
    }

    public static Specification<Factura> emitidaDesde(LocalDate desde) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get(CAMPO_FECHA_EMISION), desde);
    }

    public static Specification<Factura> emitidaHasta(LocalDate hasta) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get(CAMPO_FECHA_EMISION), hasta);
    }
}
