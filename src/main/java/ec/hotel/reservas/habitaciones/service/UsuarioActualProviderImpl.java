package ec.hotel.reservas.habitaciones.service;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.configuracion.model.Usuario;
import ec.hotel.reservas.configuracion.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Toma el usuario autenticado del contexto de seguridad. Mientras el filtro JWT no esté integrado,
 * las peticiones son anónimas y se atribuyen al usuario de sistema configurado (por defecto "admin").
 */
@Component
public class UsuarioActualProviderImpl implements UsuarioActualProvider {

    private final UsuarioRepository usuarioRepository;
    private final String usuarioSistema;

    public UsuarioActualProviderImpl(UsuarioRepository usuarioRepository,
                                     @Value("${app.auditoria.usuario-sistema:admin}") String usuarioSistema) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioSistema = usuarioSistema;
    }

    @Override
    public Usuario obtenerUsuarioActual() {
        String nombreUsuario = resolverNombreUsuario();
        return usuarioRepository.findByNombreUsuario(nombreUsuario)
                .orElseThrow(() -> new BusinessException(
                        "No se encontró el usuario responsable de la operación: " + nombreUsuario));
    }

    private String resolverNombreUsuario() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        boolean autenticado = autenticacion != null
                && autenticacion.isAuthenticated()
                && !(autenticacion instanceof AnonymousAuthenticationToken);
        return autenticado ? autenticacion.getName() : usuarioSistema;
    }
}
