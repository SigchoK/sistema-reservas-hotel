package ec.hotel.reservas.finanzas.repository;

import ec.hotel.reservas.finanzas.model.Egreso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface EgresoRepository extends JpaRepository<Egreso, Long>, JpaSpecificationExecutor<Egreso> {
}
