package ec.hotel.reservas.habitaciones.repository;

import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import ec.hotel.reservas.habitaciones.model.Habitacion;
import org.springframework.data.jpa.domain.Specification;

/**
 * Filtros dinámicos y combinables para el listado de habitaciones.
 * Agregar un nuevo criterio no obliga a crear más métodos en el repositorio.
 */
public final class HabitacionSpecifications {

    private HabitacionSpecifications() {
    }

    public static Specification<Habitacion> conEstado(EstadoHabitacion estado) {
        return (root, query, cb) -> cb.equal(root.get("estado"), estado);
    }

    public static Specification<Habitacion> conTipo(String tipo) {
        String tipoNormalizado = tipo.trim().toLowerCase();
        return (root, query, cb) -> cb.equal(cb.lower(root.get("tipo")), tipoNormalizado);
    }
}
