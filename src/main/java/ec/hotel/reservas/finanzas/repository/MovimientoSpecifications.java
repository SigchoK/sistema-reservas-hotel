package ec.hotel.reservas.finanzas.repository;

import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

/**
 * Filtros dinámicos por rango de fechas compartidos por ingresos y egresos,
 * ya que ambas entidades exponen el atributo {@code fecha}.
 */
public final class MovimientoSpecifications {

    private static final String CAMPO_FECHA = "fecha";

    private MovimientoSpecifications() {
    }

    public static <T> Specification<T> conFechaDesde(LocalDate desde) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get(CAMPO_FECHA), desde);
    }

    public static <T> Specification<T> conFechaHasta(LocalDate hasta) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get(CAMPO_FECHA), hasta);
    }
}
