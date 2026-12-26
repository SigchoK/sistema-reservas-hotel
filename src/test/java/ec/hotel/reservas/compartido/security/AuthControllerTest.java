package ec.hotel.reservas.compartido.security;

import ec.hotel.reservas.compartido.response.ResponseRest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    @Test
    @DisplayName("login devuelve 200 OK con ResponseRest y el token JWT emitido por AuthService")
    void loginExitoso() {
        LoginRequest request = new LoginRequest("admin", "Admin123*");
        LoginResponse loginResponse = new LoginResponse("jwt-token-valido", "Bearer", 3600L);
        when(authService.login(request)).thenReturn(loginResponse);

        ResponseEntity<ResponseRest<LoginResponse>> response = authController.login(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(200);
        assertThat(response.getBody().getMessage()).isEqualTo("Inicio de sesión exitoso");
        assertThat(response.getBody().getData().token()).isEqualTo("jwt-token-valido");
        assertThat(response.getBody().getData().tipo()).isEqualTo("Bearer");
        assertThat(response.getBody().getData().expiraEn()).isEqualTo(3600L);
        verify(authService).login(request);
    }

    @Test
    @DisplayName("login propaga BadCredentialsException cuando las credenciales son inválidas")
    void loginPropagaErrorDeCredenciales() {
        LoginRequest request = new LoginRequest("admin", "ClaveIncorrecta");
        when(authService.login(request)).thenThrow(new BadCredentialsException("Credenciales inválidas"));

        assertThatThrownBy(() -> authController.login(request))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Credenciales inválidas");
    }
}