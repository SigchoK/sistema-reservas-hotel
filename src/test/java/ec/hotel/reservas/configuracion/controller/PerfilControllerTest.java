package ec.hotel.reservas.configuracion.controller;

import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.configuracion.dto.AsignarPermisosRequest;
import ec.hotel.reservas.configuracion.dto.PerfilRequest;
import ec.hotel.reservas.configuracion.dto.PerfilResponse;
import ec.hotel.reservas.configuracion.service.PerfilService;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PerfilControllerTest {

    @Mock
    private PerfilService perfilService;

    @InjectMocks
    private PerfilController perfilController;

    @Test
    @DisplayName("listar corrige size menor a 1 y retorna 200 OK")
    void listarPerfiles() {
        PerfilResponse dto = new PerfilResponse(1L, "ADMIN", List.of("USUARIO_GESTIONAR"));
        when(perfilService.listar(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(dto)));

        ResponseEntity<ResponseRest<Page<PerfilResponse>>> resp = perfilController.listar(0, 0);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(perfilService).listar(captor.capture());
        assertThat(captor.getValue().getPageSize()).isEqualTo(1);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getData().getContent()).containsExactly(dto);
    }

    @Test
    @DisplayName("crear, obtenerPorId, actualizar y asignarPermisos devuelven los códigos HTTP esperados")
    void operacionesCrudYPermisos() {
        PerfilRequest req = new PerfilRequest("AUDITOR");
        PerfilResponse creado = new PerfilResponse(4L, "AUDITOR", List.of());
        AsignarPermisosRequest permReq = new AsignarPermisosRequest(List.of("REPORTE_CONSULTAR"));
        PerfilResponse conPermisos = new PerfilResponse(4L, "AUDITOR", List.of("REPORTE_CONSULTAR"));

        when(perfilService.crear(req)).thenReturn(creado);
        when(perfilService.obtenerPorId(4L)).thenReturn(creado);
        when(perfilService.actualizar(4L, req)).thenReturn(creado);
        when(perfilService.asignarPermisos(4L, permReq)).thenReturn(conPermisos);

        ResponseEntity<ResponseRest<PerfilResponse>> rCrear = perfilController.crear(req);
        assertThat(rCrear.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(rCrear.getBody().getStatus()).isEqualTo(201);

        assertThat(perfilController.obtenerPorId(4L).getBody().getData()).isEqualTo(creado);
        assertThat(perfilController.actualizar(4L, req).getBody().getMessage())
                .isEqualTo("Perfil actualizado correctamente");

        ResponseEntity<ResponseRest<PerfilResponse>> rPerm = perfilController.asignarPermisos(4L, permReq);
        assertThat(rPerm.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(rPerm.getBody().getData().permisos()).containsExactly("REPORTE_CONSULTAR");
    }
}