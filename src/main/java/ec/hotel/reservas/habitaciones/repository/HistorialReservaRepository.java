package ec.hotel.reservas.habitaciones.repository;

import ec.hotel.reservas.habitaciones.model.HistorialReserva;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistorialReservaRepository extends JpaRepository<HistorialReserva, Long> {

    @EntityGraph(attributePaths = "usuario")
    Page<HistorialReserva> findByReservaId(Long reservaId, Pageable pageable);
}
