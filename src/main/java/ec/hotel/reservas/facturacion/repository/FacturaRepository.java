package ec.hotel.reservas.facturacion.repository;

import ec.hotel.reservas.facturacion.model.Factura;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface FacturaRepository extends JpaRepository<Factura, Long>, JpaSpecificationExecutor<Factura> {

    boolean existsByReservaId(Long reservaId);

    /** Bloquea la fila de la factura (SELECT ... FOR UPDATE) para serializar pagos concurrentes sobre ella. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from Factura f where f.id = :id")
    Optional<Factura> findConBloqueoById(@Param("id") Long id);
}
