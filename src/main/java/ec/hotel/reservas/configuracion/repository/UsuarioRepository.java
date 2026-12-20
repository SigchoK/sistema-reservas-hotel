package ec.hotel.reservas.configuracion.repository;

import ec.hotel.reservas.configuracion.model.Usuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByNombreUsuario(String nombreUsuario);

    boolean existsByNombreUsuario(String nombreUsuario);

    boolean existsByNombreUsuarioAndIdNot(String nombreUsuario, Long id);

    @EntityGraph(attributePaths = "perfil")
    Optional<Usuario> findWithPerfilById(Long id);

    @EntityGraph(attributePaths = {"perfil", "perfil.permisos"})
    Optional<Usuario> findWithPerfilByNombreUsuario(String nombreUsuario);
}