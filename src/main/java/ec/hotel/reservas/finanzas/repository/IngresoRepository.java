package ec.hotel.reservas.finanzas.repository;

import ec.hotel.reservas.finanzas.model.Ingreso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface IngresoRepository extends JpaRepository<Ingreso, Long>, JpaSpecificationExecutor<Ingreso> {

    boolean existsByPagoId(Long pagoId);
}
