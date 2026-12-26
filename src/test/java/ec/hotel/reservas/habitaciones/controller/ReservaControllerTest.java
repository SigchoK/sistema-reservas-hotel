package ec.hotel.reservas.habitaciones.controller;

import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.habitaciones.dto.HistorialReservaResponse;
import ec.hotel.reservas.habitaciones.dto.HuespedRequest;
import ec.hotel.reservas.habitaciones.dto.ReservaDetalleResponse;
import ec.hotel.reservas.habitaciones.dto.ReservaHuespedesRequest;
import ec.hotel.reservas.habitaciones.dto.ReservaRequest;
import ec.hotel.reservas.habitaciones.dto.ReservaResponse;
import ec.hotel.reservas.habitaciones.dto.ReservaUpdateRequest;
import ec.hotel.reservas.habitaciones.model.AccionReserva;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.service.ReservaService;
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
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservaControllerTest {

    @Mock
    private ReservaService reservaService;

    @InjectMocks
    private ReservaController reservaController;

    private static final LocalDate ENTRADA = LocalDate.of(2026, 12, 20);
    private static final LocalDate SALIDA = LocalDate.of(2026, 12, 23);

    private static ReservaResponse reservaEjemplo(EstadoReserva estado) {
        return new ReservaResponse(1L, 10L, 2L, ENTRADA, SALIDA, 2, new BigDecimal("80.00"), estado);
    }

    private static ReservaDetalleResponse detalleEjemplo(EstadoReserva estado) {
        return new ReservaDetalleResponse(1L, 10L, 2L, ENTRADA, SALIDA, 2, new BigDecimal("80.00"), estado, List.of());
    }

    @Test
    @DisplayName("listar acota paginación y delega los filtros opcionales")
    void listarReservas() {
        ReservaResponse dto = reservaEjemplo(EstadoReserva.CONFIRMADA);
        when(reservaService.listar(eq(EstadoReserva.CONFIRMADA), eq(10L), eq(ENTRADA), eq(SALIDA), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(dto)));

        ResponseEntity<ResponseRest<Page<ReservaResponse>>> resp =
                reservaController.listar(-1, 200, EstadoReserva.CONFIRMADA, 10L, ENTRADA, SALIDA);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(reservaService).listar(eq(EstadoReserva.CONFIRMADA), eq(10L), eq(ENTRADA), eq(SALIDA), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(0);
        assertThat(captor.getValue().getPageSize()).isEqualTo(100);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getData().getContent()).containsExactly(dto);
    }

    @Test
    @DisplayName("registrarConfirmada y registrarPendiente devuelven 201 CREATED")
    void registrarConfirmadaYPendiente() {
        ReservaRequest req = new ReservaRequest(10L, 2L, ENTRADA, SALIDA, 2);
        ReservaResponse confirmada = reservaEjemplo(EstadoReserva.CONFIRMADA);
        ReservaResponse pendiente = reservaEjemplo(EstadoReserva.PENDIENTE);

        when(reservaService.registrarConfirmada(req)).thenReturn(confirmada);
        when(reservaService.registrarPendiente(req)).thenReturn(pendiente);

        ResponseEntity<ResponseRest<ReservaResponse>> rConf = reservaController.registrarConfirmada(req);
        assertThat(rConf.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(rConf.getBody().getData().estado()).isEqualTo(EstadoReserva.CONFIRMADA);

        ResponseEntity<ResponseRest<ReservaResponse>> rPend = reservaController.registrarPendiente(req);
        assertThat(rPend.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(rPend.getBody().getData().estado()).isEqualTo(EstadoReserva.PENDIENTE);
    }

    @Test
    @DisplayName("obtenerPorId, actualizar, confirmar y cancelar devuelven 200 OK")
    void consultarActualizarConfirmarYCancelar() {
        ReservaUpdateRequest updateReq = new ReservaUpdateRequest(2L, ENTRADA, SALIDA, 2);
        ReservaDetalleResponse detalle = detalleEjemplo(EstadoReserva.CONFIRMADA);
        ReservaResponse confirmada = reservaEjemplo(EstadoReserva.CONFIRMADA);
        ReservaResponse cancelada = reservaEjemplo(EstadoReserva.CANCELADA);

        when(reservaService.obtenerPorId(1L)).thenReturn(detalle);
        when(reservaService.actualizar(1L, updateReq)).thenReturn(confirmada);
        when(reservaService.confirmar(1L)).thenReturn(confirmada);
        when(reservaService.cancelar(1L)).thenReturn(cancelada);

        assertThat(reservaController.obtenerPorId(1L).getBody().getData()).isEqualTo(detalle);
        assertThat(reservaController.actualizar(1L, updateReq).getBody().getData()).isEqualTo(confirmada);
        assertThat(reservaController.confirmar(1L).getBody().getData().estado()).isEqualTo(EstadoReserva.CONFIRMADA);
        assertThat(reservaController.cancelar(1L).getBody().getData().estado()).isEqualTo(EstadoReserva.CANCELADA);
    }

    @Test
    @DisplayName("actualizarHuespedes, registrarEntrada, registrarSalida y consultarHistorial funcionan correctamente")
    void huespedesEstadiaEHistorial() {
        ReservaHuespedesRequest hReq = new ReservaHuespedesRequest(
                List.of(new HuespedRequest("CEDULA", "0912345678", "Ana", "Pérez")));
        ReservaDetalleResponse enCurso = detalleEjemplo(EstadoReserva.EN_CURSO);
        ReservaDetalleResponse finalizada = detalleEjemplo(EstadoReserva.FINALIZADA);
        HistorialReservaResponse hist = new HistorialReservaResponse(
                1L, 1L, 1L, "admin", AccionReserva.CREACION, Map.of("estado", "CONFIRMADA"),
                OffsetDateTime.of(2026, 12, 20, 10, 0, 0, 0, ZoneOffset.UTC));

        when(reservaService.actualizarHuespedes(1L, hReq)).thenReturn(detalleEjemplo(EstadoReserva.CONFIRMADA));
        when(reservaService.registrarEntrada(1L)).thenReturn(enCurso);
        when(reservaService.registrarSalida(1L)).thenReturn(finalizada);
        when(reservaService.consultarHistorial(eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(hist)));

        assertThat(reservaController.actualizarHuespedes(1L, hReq).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reservaController.registrarEntrada(1L).getBody().getData().estado()).isEqualTo(EstadoReserva.EN_CURSO);
        assertThat(reservaController.registrarSalida(1L).getBody().getData().estado()).isEqualTo(EstadoReserva.FINALIZADA);

        ResponseEntity<ResponseRest<Page<HistorialReservaResponse>>> rHist =
                reservaController.consultarHistorial(1L, 0, 20);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(reservaService).consultarHistorial(eq(1L), captor.capture());
        assertThat(captor.getValue().getSort()).isEqualTo(Sort.by("fechaHora", "id").ascending());
        assertThat(rHist.getBody().getData().getContent()).containsExactly(hist);
    }
}
