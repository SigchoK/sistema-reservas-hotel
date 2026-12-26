package ec.hotel.reservas.habitaciones.service;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.configuracion.model.Usuario;
import ec.hotel.reservas.configuracion.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioActualProviderImplTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    private UsuarioActualProviderImpl provider;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        provider = new UsuarioActualProviderImpl(usuarioRepository, "admin");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("devuelve el usuario autenticado presente en SecurityContextHolder")
    void devuelveUsuarioAutenticado() {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "recepcion1", null, List.of(new SimpleGrantedAuthority("RESERVA_REGISTRAR")));
        SecurityContextHolder.getContext().setAuthentication(auth);

        Usuario recepcion = Usuario.builder().id(3L).nombreUsuario("recepcion1").build();
        when(usuarioRepository.findByNombreUsuario("recepcion1")).thenReturn(Optional.of(recepcion));

        assertThat(provider.obtenerUsuarioActual()).isEqualTo(recepcion);
    }

    @Test
    @DisplayName("usa el usuario del sistema cuando no hay autenticación o la sesión es anónima")
    void usaUsuarioSistemaCuandoNoHayAutenticacionOEsAnonima() {
        Usuario admin = Usuario.builder().id(1L).nombreUsuario("admin").build();
        when(usuarioRepository.findByNombreUsuario("admin")).thenReturn(Optional.of(admin));

        assertThat(provider.obtenerUsuarioActual()).isEqualTo(admin);

        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
        assertThat(provider.obtenerUsuarioActual()).isEqualTo(admin);
    }

    @Test
    @DisplayName("lanza BusinessException cuando el usuario resuelto no existe en base de datos")
    void lanzaExcepcionSiUsuarioNoExiste() {
        when(usuarioRepository.findByNombreUsuario("admin")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> provider.obtenerUsuarioActual())
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("admin");
    }
}

