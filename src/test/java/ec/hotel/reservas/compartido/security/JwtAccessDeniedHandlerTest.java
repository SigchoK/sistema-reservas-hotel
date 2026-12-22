package ec.hotel.reservas.compartido.security;

import ec.hotel.reservas.compartido.response.ErrorRest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAccessDeniedHandlerTest {

    @Test
    @DisplayName("responde 403 Forbidden con cuerpo JSON ErrorRest y ruta solicitada")
    void escribeRespuesta403EnFormatoErrorRest() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        JwtAccessDeniedHandler handler = new JwtAccessDeniedHandler(objectMapper);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/egresos");
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.handle(request, response, new AccessDeniedException("Permiso insuficiente"));

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat(response.getCharacterEncoding()).isEqualTo(StandardCharsets.UTF_8.name());

        ErrorRest body = objectMapper.readValue(
                response.getContentAsString(StandardCharsets.UTF_8), ErrorRest.class);
        assertThat(body.getStatus()).isEqualTo(403);
        assertThat(body.getError()).isEqualTo("Forbidden");
        assertThat(body.getMessage()).contains("Acceso denegado");
        assertThat(body.getPath()).isEqualTo("/api/v1/egresos");
        assertThat(body.getTimestamp()).isNotNull();
    }
}