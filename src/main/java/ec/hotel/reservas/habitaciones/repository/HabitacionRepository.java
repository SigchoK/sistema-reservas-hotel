package ec.hotel.reservas.habitaciones.repository;

import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.model.Habitacion;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;

public interface HabitacionRepository extends JpaRepository<Habitacion, Long>, JpaSpecificationExecutor<Habitacion> {

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

    Page<Habitacion> findByEstado(EstadoHabitacion estado, Pageable pageable);

    /**
     * Habitaciones en el estado indicado sin reservas ocupantes que se crucen con [entrada, salida).
     * La fecha de salida de una reserva no bloquea la entrada de otra el mismo día.
     */
    @Query(value = """
            select h from Habitacion h
            where h.estado = :estado
              and not exists (
                  select r.id from Reserva r
                  where r.habitacion = h
                    and r.estado in :estadosOcupantes
                    and r.fechaEntrada < :salida
                    and r.fechaSalida > :entrada)
            """,
            countQuery = """
            select count(h) from Habitacion h
            where h.estado = :estado
              and not exists (
                  select r.id from Reserva r
                  where r.habitacion = h
                    and r.estado in :estadosOcupantes
                    and r.fechaEntrada < :salida
                    and r.fechaSalida > :entrada)
            """)
    Page<Habitacion> findDisponibles(@Param("estado") EstadoHabitacion estado,
                                     @Param("estadosOcupantes") Collection<EstadoReserva> estadosOcupantes,
                                     @Param("entrada") LocalDate entrada,
                                     @Param("salida") LocalDate salida,
                                     Pageable pageable);

    /** Bloquea la fila de la habitación para serializar reservas concurrentes sobre ella. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Habitacion h where h.id = :id")
    Optional<Habitacion> findConBloqueoById(@Param("id") Long id);
}
