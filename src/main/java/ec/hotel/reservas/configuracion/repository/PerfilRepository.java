package ec.hotel.reservas.configuracion.repository;

import ec.hotel.reservas.configuracion.model.Perfil;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PerfilRepository extends JpaRepository<Perfil, Long> {

    Optional<Perfil> findByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    @EntityGraph(attributePaths = "permisos")
    Optional<Perfil> findWithPermisosById(Long id);
}