package ec.hotel.reservas.compartido.security;

import ec.hotel.reservas.compartido.response.ErrorRest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthenticationEntryPointTest {

    @Test
    @DisplayName("responde 401 Unauthorized con cuerpo JSON ErrorRest y ruta solicitada")
    void escribeRespuesta401EnFormatoErrorRest() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        JwtAuthenticationEntryPoint entryPoint = new JwtAuthenticationEntryPoint(objectMapper);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/usuarios");
        MockHttpServletResponse response = new MockHttpServletResponse();

        entryPoint.commence(request, response, new BadCredentialsException("Token ausente"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat(response.getCharacterEncoding()).isEqualTo(StandardCharsets.UTF_8.name());

        ErrorRest body = objectMapper.readValue(
                response.getContentAsString(StandardCharsets.UTF_8), ErrorRest.class);
        assertThat(body.getStatus()).isEqualTo(401);
        assertThat(body.getError()).isEqualTo("Unauthorized");
        assertThat(body.getMessage()).contains("No autenticado");
        assertThat(body.getPath()).isEqualTo("/api/v1/usuarios");
        assertThat(body.getTimestamp()).isNotNull();
    }
}