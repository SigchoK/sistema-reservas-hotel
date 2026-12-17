package ec.hotel.reservas.habitaciones.repository;

import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.model.Reserva;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;

public interface ReservaRepository extends JpaRepository<Reserva, Long>, JpaSpecificationExecutor<Reserva> {

    /**
     * Indica si la habitación tiene reservas en los estados dados que se crucen con [entrada, salida).
     * reservaIdExcluida permite ignorar la propia reserva al confirmarla o modificarla.
     */
    @Query("""
            select count(r) > 0 from Reserva r
            where r.habitacion.id = :habitacionId
              and r.estado in :estados
              and r.fechaEntrada < :salida
              and r.fechaSalida > :entrada
              and (:reservaIdExcluida is null or r.id <> :reservaIdExcluida)
            """)
    boolean existeSolapamiento(@Param("habitacionId") Long habitacionId,
                               @Param("estados") Collection<EstadoReserva> estados,
                               @Param("entrada") LocalDate entrada,
                               @Param("salida") LocalDate salida,
                               @Param("reservaIdExcluida") Long reservaIdExcluida);

    @EntityGraph(attributePaths = {"huespedes", "huespedes.huesped"})
    Optional<Reserva> findDetalleById(Long id);
}
