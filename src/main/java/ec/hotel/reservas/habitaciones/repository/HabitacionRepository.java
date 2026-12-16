package ec.hotel.reservas.habitaciones.repository;

import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import ec.hotel.reservas.habitaciones.model.Habitacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface HabitacionRepository extends JpaRepository<Habitacion, Long>, JpaSpecificationExecutor<Habitacion> {

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

    Page<Habitacion> findByEstado(EstadoHabitacion estado, Pageable pageable);
}
