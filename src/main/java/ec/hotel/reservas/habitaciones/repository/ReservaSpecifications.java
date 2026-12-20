package ec.hotel.reservas.habitaciones.repository;

import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.model.Reserva;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

public final class ReservaSpecifications {

    private ReservaSpecifications() {
    }

    public static Specification<Reserva> conEstado(EstadoReserva estado) {
        return (root, query, cb) -> cb.equal(root.get("estado"), estado);
    }

    public static Specification<Reserva> conCliente(Long clienteId) {
        return (root, query, cb) -> cb.equal(root.get("cliente").get("id"), clienteId);
    }

    /** Reservas cuya estancia termina en o después de la fecha indicada. */
    public static Specification<Reserva> desde(LocalDate desde) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("fechaSalida"), desde);
    }

    /** Reservas cuya estancia empieza en o antes de la fecha indicada. */
    public static Specification<Reserva> hasta(LocalDate hasta) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("fechaEntrada"), hasta);
    }
}
