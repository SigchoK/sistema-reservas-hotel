package ec.hotel.reservas.compartido.security;

import ec.hotel.reservas.configuracion.model.Perfil;
import ec.hotel.reservas.configuracion.model.Permiso;
import ec.hotel.reservas.configuracion.model.Usuario;
import ec.hotel.reservas.configuracion.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    @Test
    @DisplayName("carga UserDetails habilitado con los permisos del perfil cuando el usuario está activo")
    void cargaUsuarioActivoConPermisos() {
        Perfil perfil = Perfil.builder()
                .id(1L)
                .nombre("ADMIN")
                .permisos(Set.of(
                        Permiso.builder().id(1L).codigo("USUARIO_GESTIONAR").build(),
                        Permiso.builder().id(2L).codigo("REPORTE_CONSULTAR").build()
                ))
                .build();
        Usuario usuario = Usuario.builder()
                .id(1L)
                .nombreUsuario("admin")
                .passwordHash("$2a$10$hashSeguro")
                .perfil(perfil)
                .activo(true)
                .build();

        when(usuarioRepository.findWithPerfilByNombreUsuario("admin")).thenReturn(Optional.of(usuario));

        UserDetails detalles = userDetailsService.loadUserByUsername("admin");

        assertThat(detalles.getUsername()).isEqualTo("admin");
        assertThat(detalles.getPassword()).isEqualTo("$2a$10$hashSeguro");
        assertThat(detalles.isEnabled()).isTrue();
        assertThat(detalles.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("USUARIO_GESTIONAR", "REPORTE_CONSULTAR");
    }

    @Test
    @DisplayName("marca UserDetails como deshabilitado cuando el usuario tiene activo=false")
    void marcaUsuarioInactivoComoDeshabilitado() {
        Perfil perfil = Perfil.builder().id(2L).nombre("RECEPCION").permisos(Set.of()).build();
        Usuario usuario = Usuario.builder()
                .id(2L)
                .nombreUsuario("recepcion_inactiva")
                .passwordHash("$2a$10$hash")
                .perfil(perfil)
                .activo(false)
                .build();

        when(usuarioRepository.findWithPerfilByNombreUsuario("recepcion_inactiva"))
                .thenReturn(Optional.of(usuario));

        UserDetails detalles = userDetailsService.loadUserByUsername("recepcion_inactiva");

        assertThat(detalles.isEnabled()).isFalse();
    }

    @Test
    @DisplayName("lanza UsernameNotFoundException cuando el usuario no existe")
    void lanzaExcepcionSiNoExisteUsuario() {
        when(usuarioRepository.findWithPerfilByNombreUsuario("desconocido"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("desconocido"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("desconocido");
    }
}