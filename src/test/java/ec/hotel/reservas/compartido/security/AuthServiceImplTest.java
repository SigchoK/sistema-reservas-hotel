package ec.hotel.reservas.compartido.security;

import ec.hotel.reservas.configuracion.model.Perfil;
import ec.hotel.reservas.configuracion.model.Usuario;
import ec.hotel.reservas.configuracion.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    private static Usuario usuario(boolean activo) {
        return Usuario.builder()
                .id(1L)
                .nombreUsuario("admin")
                .passwordHash("$2a$10$hash")
                .perfil(Perfil.builder().id(1L).nombre("ADMIN").build())
                .activo(activo)
                .build();
    }

    @Test
    @DisplayName("emite JWT Bearer cuando las credenciales son válidas y la cuenta está activa")
    void loginExitoso() {
        Usuario admin = usuario(true);
        when(usuarioRepository.findWithPerfilByNombreUsuario("admin")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("Admin123*", "$2a$10$hash")).thenReturn(true);
        when(jwtService.generarToken(admin)).thenReturn("jwt-token-valido");
        when(jwtService.getExpiracionSegundos()).thenReturn(3600L);

        LoginResponse response = authService.login(new LoginRequest(" admin ", "Admin123*"));

        assertThat(response.token()).isEqualTo("jwt-token-valido");
        assertThat(response.tipo()).isEqualTo("Bearer");
        assertThat(response.expiraEn()).isEqualTo(3600L);
    }

    @Test
    @DisplayName("rechaza con DisabledException (401) si la cuenta está desactivada")
    void rechazaUsuarioDesactivado() {
        when(usuarioRepository.findWithPerfilByNombreUsuario("admin")).thenReturn(Optional.of(usuario(false)));

        assertThatThrownBy(() -> authService.login(new LoginRequest("admin", "Admin123*")))
                .isInstanceOf(DisabledException.class);
        verifyNoInteractions(passwordEncoder, jwtService);
    }

    @Test
    @DisplayName("rechaza con BadCredentialsException (401) si la contraseña no coincide")
    void rechazaPasswordIncorrecta() {
        when(usuarioRepository.findWithPerfilByNombreUsuario("admin")).thenReturn(Optional.of(usuario(true)));
        when(passwordEncoder.matches("incorrecta", "$2a$10$hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("admin", "incorrecta")))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(jwtService);
    }

    @Test
    @DisplayName("rechaza con BadCredentialsException (401) si el usuario no existe")
    void rechazaUsuarioInexistente() {
        when(usuarioRepository.findWithPerfilByNombreUsuario("fantasma")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("fantasma", "Admin123*")))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(passwordEncoder, jwtService);
    }
}