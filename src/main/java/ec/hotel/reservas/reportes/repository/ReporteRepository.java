package ec.hotel.reservas.reportes.repository;

import ec.hotel.reservas.finanzas.model.AsientoContable;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.model.Habitacion;
import ec.hotel.reservas.habitaciones.model.Reserva;
import ec.hotel.reservas.habitaciones.model.ReservaHuesped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Repository
public class ReporteRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public List<AsientoContable> buscarAsientosParaLibroDiario(LocalDate desde, LocalDate hasta) {
        StringBuilder jpql = new StringBuilder("""
                SELECT DISTINCT a
                FROM AsientoContable a
                LEFT JOIN FETCH a.lineas l
                LEFT JOIN FETCH l.cuenta c
                WHERE 1 = 1
                """);
        if (desde != null) {
            jpql.append(" AND a.fecha >= :desde");
        }
        if (hasta != null) {
            jpql.append(" AND a.fecha <= :hasta");
        }
        jpql.append(" ORDER BY a.fecha ASC, a.id ASC");

        TypedQuery<AsientoContable> query = entityManager.createQuery(jpql.toString(), AsientoContable.class);
        if (desde != null) {
            query.setParameter("desde", desde);
        }
        if (hasta != null) {
            query.setParameter("hasta", hasta);
        }
        return query.getResultList();
    }

    public List<ReservaHuesped> buscarHuespedesConReserva(LocalDate desde, LocalDate hasta) {
        StringBuilder jpql = new StringBuilder("""
                SELECT rh
                FROM ReservaHuesped rh
                JOIN FETCH rh.huesped h
                JOIN FETCH rh.reserva r
                JOIN FETCH r.habitacion hab
                WHERE 1 = 1
                """);
        if (desde != null) {
            jpql.append(" AND r.fechaSalida >= :desde");
        }
        if (hasta != null) {
            jpql.append(" AND r.fechaEntrada <= :hasta");
        }
        jpql.append(" ORDER BY r.fechaEntrada DESC, r.id DESC, h.apellidos ASC, h.nombres ASC");

        TypedQuery<ReservaHuesped> query = entityManager.createQuery(jpql.toString(), ReservaHuesped.class);
        if (desde != null) {
            query.setParameter("desde", desde);
        }
        if (hasta != null) {
            query.setParameter("hasta", hasta);
        }
        return query.getResultList();
    }

    public List<Habitacion> listarHabitaciones() {
        return entityManager.createQuery(
                "SELECT h FROM Habitacion h ORDER BY h.codigo ASC",
                Habitacion.class
        ).getResultList();
    }

    public List<Reserva> buscarReservasParaOcupacion(
            LocalDate desde,
            LocalDate hasta,
            Collection<EstadoReserva> estados
    ) {
        return entityManager.createQuery("""
                        SELECT r
                        FROM Reserva r
                        JOIN FETCH r.habitacion h
                        WHERE r.estado IN :estados
                          AND r.fechaEntrada <= :hasta
                          AND r.fechaSalida > :desde
                        ORDER BY h.codigo ASC, r.fechaEntrada ASC
                        """, Reserva.class)
                .setParameter("estados", estados)
                .setParameter("desde", desde)
                .setParameter("hasta", hasta)
                .getResultList();
    }
}