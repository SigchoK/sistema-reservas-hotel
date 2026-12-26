package ec.hotel.reservas.finanzas.controller;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.finanzas.dto.EgresoRequest;
import ec.hotel.reservas.finanzas.dto.EgresoResponse;
import ec.hotel.reservas.finanzas.dto.IngresoResponse;
import ec.hotel.reservas.finanzas.service.FinanzasService;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinanzasControllerTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);
    private static final Sort ORDEN_ESPERADO = Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id"));

    @Mock
    private FinanzasService finanzasService;

    @InjectMocks
    private FinanzasController finanzasController;

    private static IngresoResponse ingresoEjemplo() {
        return new IngresoResponse(7L, 20L, new BigDecimal("100.00"), LocalDate.of(2026, 12, 10),
                3L, "1.1.01", "Caja", 50L);
    }

    private static EgresoResponse egresoEjemplo() {
        return new EgresoResponse(1L, "Mantenimiento", new BigDecimal("150.00"), LocalDate.of(2026, 12, 10),
                8L, "5.1.01", "Gastos de mantenimiento", 51L);
    }

    @Test
    @DisplayName("listarIngresos ordena por fecha e id descendentes, acota paginación y delega el rango")
    void listarIngresos() {
        IngresoResponse dto = ingresoEjemplo();
        when(finanzasService.listarIngresos(eq(DESDE), eq(HASTA), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(dto)));

        ResponseEntity<ResponseRest<Page<IngresoResponse>>> resp =
                finanzasController.listarIngresos(DESDE, HASTA, -1, 250);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(finanzasService).listarIngresos(eq(DESDE), eq(HASTA), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(100);
        assertThat(captor.getValue().getSort()).isEqualTo(ORDEN_ESPERADO);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getMessage()).isEqualTo("Ingresos consultados correctamente");
        assertThat(resp.getBody().getData().getContent()).containsExactly(dto);
    }

    @Test
    @DisplayName("listarEgresos sin filtros usa tamaño mínimo 1 y conserva la página solicitada")
    void listarEgresos() {
        EgresoResponse dto = egresoEjemplo();
        when(finanzasService.listarEgresos(isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(dto)));

        ResponseEntity<ResponseRest<Page<EgresoResponse>>> resp =
                finanzasController.listarEgresos(null, null, 3, -5);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(finanzasService).listarEgresos(isNull(), isNull(), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(3);
        assertThat(captor.getValue().getPageSize()).isEqualTo(1);
        assertThat(captor.getValue().getSort()).isEqualTo(ORDEN_ESPERADO);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getMessage()).isEqualTo("Egresos consultados correctamente");
        assertThat(resp.getBody().getData().getContent()).containsExactly(dto);
    }

    @Test
    @DisplayName("listarIngresos propaga la BusinessException si el rango de fechas es inválido")
    void listarIngresosRangoInvalido() {
        when(finanzasService.listarIngresos(eq(HASTA), eq(DESDE), any(Pageable.class)))
                .thenThrow(new BusinessException("La fecha 'hasta' debe ser igual o posterior a la fecha 'desde'"));

        assertThatThrownBy(() -> finanzasController.listarIngresos(HASTA, DESDE, 0, 10))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("hasta");
    }

    @Test
    @DisplayName("registrarEgreso responde 201 con el egreso y su asiento contable")
    void registrarEgreso() {
        EgresoRequest request = new EgresoRequest("Mantenimiento", new BigDecimal("150.00"),
                LocalDate.of(2026, 12, 10), 8L);
        EgresoResponse creado = egresoEjemplo();
        when(finanzasService.registrarEgreso(request)).thenReturn(creado);

        ResponseEntity<ResponseRest<EgresoResponse>> resp = finanzasController.registrarEgreso(request);

        verify(finanzasService).registrarEgreso(request);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody().getStatus()).isEqualTo(201);
        assertThat(resp.getBody().getMessage()).isEqualTo("Egreso registrado correctamente");
        assertThat(resp.getBody().getData().monto()).isEqualByComparingTo("150.00");
        assertThat(resp.getBody().getData().cuentaCodigo()).isEqualTo("5.1.01");
        assertThat(resp.getBody().getData().asientoId()).isEqualTo(51L);
    }

    @Test
    @DisplayName("registrarEgreso propaga la BusinessException si la cuenta no es de tipo GASTO")
    void registrarEgresoCuentaInvalida() {
        EgresoRequest request = new EgresoRequest("Compra", new BigDecimal("10.00"), LocalDate.of(2026, 12, 10), 3L);
        when(finanzasService.registrarEgreso(request))
                .thenThrow(new BusinessException("El egreso debe registrarse en una cuenta de tipo GASTO"));

        assertThatThrownBy(() -> finanzasController.registrarEgreso(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("GASTO");
    }
}
