package ec.hotel.reservas.compartido.exception;

import ec.hotel.reservas.compartido.response.ErrorRest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest("POST", "/api/v1/reservas");
    }

    @Test
    @DisplayName("handleNotFound devuelve 404 con el mensaje de la excepción")
    void handleNotFound() {
        ResponseEntity<ErrorRest> resp = handler.handleNotFound(
                new ResourceNotFoundException("Habitación no encontrada"), request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getStatus()).isEqualTo(404);
        assertThat(resp.getBody().getMessage()).isEqualTo("Habitación no encontrada");
        assertThat(resp.getBody().getPath()).isEqualTo("/api/v1/reservas");
        assertThat(resp.getBody().getDetails()).isNull();
    }

    @Test
    @DisplayName("handleConflict devuelve 409 Conflict")
    void handleConflict() {
        ResponseEntity<ErrorRest> resp = handler.handleConflict(
                new ConflictException("La habitación ya está reservada"), request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getStatus()).isEqualTo(409);
        assertThat(resp.getBody().getMessage()).isEqualTo("La habitación ya está reservada");
    }

    @Test
    @DisplayName("handleBusiness devuelve 422 Unprocessable Content")
    void handleBusiness() {
        ResponseEntity<ErrorRest> resp = handler.handleBusiness(
                new BusinessException("La fecha de salida debe ser posterior a la entrada"), request);

        assertThat(resp.getStatusCode().value()).isEqualTo(422);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getStatus()).isEqualTo(422);
        assertThat(resp.getBody().getMessage()).isEqualTo("La fecha de salida debe ser posterior a la entrada");
    }

    @Test
    @DisplayName("handleValidation devuelve 400 con el mapa de errores por campo")
    void handleValidation() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(
                new FieldError("cliente", "correo", "debe ser un correo válido"),
                new FieldError("cliente", "nombres", "es obligatorio")
        ));

        ResponseEntity<ErrorRest> resp = handler.handleValidation(ex, request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getStatus()).isEqualTo(400);
        assertThat(resp.getBody().getMessage()).isEqualTo("Error de validación en los datos enviados");
        assertThat(resp.getBody().getDetails())
                .containsEntry("correo", "debe ser un correo válido")
                .containsEntry("nombres", "es obligatorio");
    }

    @Test
    @DisplayName("handleNotReadable devuelve 400 para JSON mal formado")
    void handleNotReadable() {
        HttpMessageNotReadableException ex = mock(HttpMessageNotReadableException.class);

        ResponseEntity<ErrorRest> resp = handler.handleNotReadable(ex, request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getMessage()).contains("formato inválido");
    }

    @Test
    @DisplayName("handleTypeMismatch devuelve 400 indicando nombre y valor del parámetro")
    void handleTypeMismatch() {
        MethodArgumentTypeMismatchException ex = mock(MethodArgumentTypeMismatchException.class);
        when(ex.getName()).thenReturn("id");
        when(ex.getValue()).thenReturn("abc");

        ResponseEntity<ErrorRest> resp = handler.handleTypeMismatch(ex, request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getMessage()).contains("id").contains("abc");
    }

    @Test
    @DisplayName("handleMissingParameter devuelve 400 indicando el parámetro obligatorio")
    void handleMissingParameter() {
        MissingServletRequestParameterException ex =
                new MissingServletRequestParameterException("desde", "LocalDate");

        ResponseEntity<ErrorRest> resp = handler.handleMissingParameter(ex, request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getMessage()).contains("desde").contains("obligatorio");
    }

    @Test
    @DisplayName("handleDataIntegrity devuelve 409 ante violación de restricciones SQL")
    void handleDataIntegrity() {
        ResponseEntity<ErrorRest> resp = handler.handleDataIntegrity(
                new DataIntegrityViolationException("duplicate key"), request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getMessage()).contains("integridad de datos");
    }

    @Test
    @DisplayName("handleOptimisticLock devuelve 409 ante colisión de concurrencia optimista")
    void handleOptimisticLock() {
        ResponseEntity<ErrorRest> resp = handler.handleOptimisticLock(
                new ObjectOptimisticLockingFailureException("Reserva", 1L), request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getMessage()).contains("modificado por otra operación");
    }

    @Test
    @DisplayName("handleAuthentication devuelve 401 con el mensaje de autenticación")
    void handleAuthentication() {
        ResponseEntity<ErrorRest> resp = handler.handleAuthentication(
                new BadCredentialsException("Credenciales inválidas"), request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getStatus()).isEqualTo(401);
        assertThat(resp.getBody().getMessage()).isEqualTo("Credenciales inválidas");
    }

    @Test
    @DisplayName("handleAccessDenied devuelve 403 Forbidden")
    void handleAccessDenied() {
        ResponseEntity<ErrorRest> resp = handler.handleAccessDenied(
                new AccessDeniedException("Sin permiso"), request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getStatus()).isEqualTo(403);
        assertThat(resp.getBody().getMessage()).contains("Acceso denegado");
    }

    @Test
    @DisplayName("handleGeneral devuelve 500 con mensaje genérico sin filtrar detalles internos")
    void handleGeneral() {
        ResponseEntity<ErrorRest> resp = handler.handleGeneral(
                new RuntimeException("Detalle sensible interno de BD"), request);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getStatus()).isEqualTo(500);
        assertThat(resp.getBody().getMessage()).isEqualTo("Error interno del servidor");
        assertThat(resp.getBody().getTimestamp()).isNotNull();
    }
}