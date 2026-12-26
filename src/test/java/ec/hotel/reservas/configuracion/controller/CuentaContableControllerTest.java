package ec.hotel.reservas.configuracion.controller;

import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.configuracion.dto.CuentaContableRequest;
import ec.hotel.reservas.configuracion.dto.CuentaContableResponse;
import ec.hotel.reservas.configuracion.model.TipoCuenta;
import ec.hotel.reservas.configuracion.service.CuentaContableService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CuentaContableControllerTest {

    @Mock
    private CuentaContableService cuentaService;

    @InjectMocks
    private CuentaContableController cuentaController;

    private static CuentaContableResponse cuentaEjemplo() {
        return new CuentaContableResponse(1L, "1.1.01", "Caja", TipoCuenta.ACTIVO, 2L, "1.1", true);
    }

    @Test
    @DisplayName("listar ordena por codigo ascendente, acota paginación y delega filtros")
    void listarCuentas() {
        CuentaContableResponse dto = cuentaEjemplo();
        when(cuentaService.listar(eq(TipoCuenta.ACTIVO), eq(true), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(dto)));

        ResponseEntity<ResponseRest<Page<CuentaContableResponse>>> resp =
                cuentaController.listar(TipoCuenta.ACTIVO, true, -1, 200);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(cuentaService).listar(eq(TipoCuenta.ACTIVO), eq(true), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(0);
        assertThat(captor.getValue().getPageSize()).isEqualTo(100);
        assertThat(captor.getValue().getSort()).isEqualTo(Sort.by("codigo").ascending());
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getData().getContent()).containsExactly(dto);
    }

    @Test
    @DisplayName("crear, obtenerPorId y actualizar devuelven 201 y 200 con la cuenta procesada")
    void crearConsultarYActualizar() {
        CuentaContableRequest req = new CuentaContableRequest("1.1.01", "Caja", TipoCuenta.ACTIVO, 2L, true);
        CuentaContableResponse dto = cuentaEjemplo();

        when(cuentaService.crear(req)).thenReturn(dto);
        when(cuentaService.obtenerPorId(1L)).thenReturn(dto);
        when(cuentaService.actualizar(1L, req)).thenReturn(dto);

        ResponseEntity<ResponseRest<CuentaContableResponse>> rCrear = cuentaController.crear(req);
        assertThat(rCrear.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(rCrear.getBody().getStatus()).isEqualTo(201);
        assertThat(rCrear.getBody().getData()).isEqualTo(dto);

        assertThat(cuentaController.obtenerPorId(1L).getBody().getData()).isEqualTo(dto);
        assertThat(cuentaController.actualizar(1L, req).getBody().getMessage())
                .isEqualTo("Cuenta contable actualizada correctamente");
    }
}