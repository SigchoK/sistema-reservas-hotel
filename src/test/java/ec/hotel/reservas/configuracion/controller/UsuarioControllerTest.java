package ec.hotel.reservas.configuracion.controller;

import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.configuracion.dto.UsuarioCreateRequest;
import ec.hotel.reservas.configuracion.dto.UsuarioResponse;
import ec.hotel.reservas.configuracion.dto.UsuarioUpdateRequest;
import ec.hotel.reservas.configuracion.service.UsuarioService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioControllerTest {

    @Mock
    private UsuarioService usuarioService;

    @InjectMocks
    private UsuarioController usuarioController;

    private static UsuarioResponse usuarioEjemplo() {
        return new UsuarioResponse(1L, 1L, "ADMIN", "Admin", "Sistema", "admin", true);
    }

    @Test
    @DisplayName("listar acota parámetros page/size y retorna 200 OK")
    void listarAcotaPaginacion() {
        when(usuarioService.listar(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(usuarioEjemplo())));

        ResponseEntity<ResponseRest<Page<UsuarioResponse>>> resp = usuarioController.listar(-3, 500);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(usuarioService).listar(captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(0);
        assertThat(captor.getValue().getPageSize()).isEqualTo(100);
        assertThat(captor.getValue().getSort()).isEqualTo(Sort.by("id").ascending());

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getMessage()).isEqualTo("Usuarios consultados correctamente");
        assertThat(resp.getBody().getData().getContent()).hasSize(1);
    }

    @Test
    @DisplayName("crear retorna 201 CREATED con el usuario registrado")
    void crearRetorna201() {
        UsuarioCreateRequest req = new UsuarioCreateRequest(1L, "Ana", "Gómez", "agomez", "Clave1234");
        UsuarioResponse dto = usuarioEjemplo();
        when(usuarioService.crear(req)).thenReturn(dto);

        ResponseEntity<ResponseRest<UsuarioResponse>> resp = usuarioController.crear(req);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getStatus()).isEqualTo(201);
        assertThat(resp.getBody().getData()).isEqualTo(dto);
    }

    @Test
    @DisplayName("obtenerPorId, actualizar y desactivar delegan en UsuarioService y retornan 200 OK")
    void consultarActualizarYDesactivar() {
        UsuarioResponse activo = usuarioEjemplo();
        UsuarioResponse inactivo = new UsuarioResponse(1L, 1L, "ADMIN", "Admin", "Sistema", "admin", false);
        UsuarioUpdateRequest updateReq = new UsuarioUpdateRequest(1L, "Admin", "Sistema", "admin", null, true);

        when(usuarioService.obtenerPorId(1L)).thenReturn(activo);
        when(usuarioService.actualizar(1L, updateReq)).thenReturn(activo);
        when(usuarioService.desactivar(1L)).thenReturn(inactivo);

        assertThat(usuarioController.obtenerPorId(1L).getBody().getData()).isEqualTo(activo);
        assertThat(usuarioController.actualizar(1L, updateReq).getBody().getMessage())
                .isEqualTo("Usuario actualizado correctamente");
        ResponseEntity<ResponseRest<UsuarioResponse>> desact = usuarioController.desactivar(1L);
        assertThat(desact.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(desact.getBody().getData().activo()).isFalse();
    }
}