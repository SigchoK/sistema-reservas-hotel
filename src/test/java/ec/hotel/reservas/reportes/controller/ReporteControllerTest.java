package ec.hotel.reservas.reportes.controller;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.reportes.dto.AsientoLibroDiarioDTO;
import ec.hotel.reservas.reportes.dto.HabitacionOcupacionDTO;
import ec.hotel.reservas.reportes.dto.HuespedReporteDTO;
import ec.hotel.reservas.reportes.dto.LibroDiarioReporteDTO;
import ec.hotel.reservas.reportes.dto.OcupacionReporteDTO;
import ec.hotel.reservas.reportes.service.ReporteService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReporteControllerTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    @Mock
    private ReporteService reporteService;

    @InjectMocks
    private ReporteController reporteController;

    @Test
    @DisplayName("libro diario responde 200 con los totales cuadrados calculados por el servicio")
    void obtenerLibroDiario() {
        LibroDiarioReporteDTO reporte = LibroDiarioReporteDTO.builder()
                .desde(DESDE)
                .hasta(HASTA)
                .cantidadAsientos(2)
                .totalDebe(new BigDecimal("350.00"))
                .totalHaber(new BigDecimal("350.00"))
                .cuadrado(true)
                .asientos(List.of(
                        AsientoLibroDiarioDTO.builder().asientoId(1L).totalDebe(new BigDecimal("150.00"))
                                .totalHaber(new BigDecimal("150.00")).cuadrado(true).lineas(List.of()).build(),
                        AsientoLibroDiarioDTO.builder().asientoId(2L).totalDebe(new BigDecimal("200.00"))
                                .totalHaber(new BigDecimal("200.00")).cuadrado(true).lineas(List.of()).build()))
                .build();
        when(reporteService.obtenerLibroDiario(DESDE, HASTA)).thenReturn(reporte);

        ResponseEntity<ResponseRest<LibroDiarioReporteDTO>> resp = reporteController.obtenerLibroDiario(DESDE, HASTA);

        verify(reporteService).obtenerLibroDiario(DESDE, HASTA);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getStatus()).isEqualTo(200);
        assertThat(resp.getBody().getMessage()).isEqualTo("Reporte de libro diario generado exitosamente");
        LibroDiarioReporteDTO data = resp.getBody().getData();
        assertThat(data.getTotalDebe()).isEqualByComparingTo("350.00");
        assertThat(data.getTotalHaber()).isEqualByComparingTo(data.getTotalDebe());
        assertThat(data.isCuadrado()).isTrue();
        assertThat(data.getAsientos()).extracting(AsientoLibroDiarioDTO::getAsientoId).containsExactly(1L, 2L);
    }

    @Test
    @DisplayName("libro diario acepta filtros nulos y propaga la BusinessException del servicio")
    void obtenerLibroDiarioSinFiltrosYConError() {
        LibroDiarioReporteDTO vacio = LibroDiarioReporteDTO.builder()
                .cantidadAsientos(0)
                .totalDebe(BigDecimal.ZERO.setScale(2))
                .totalHaber(BigDecimal.ZERO.setScale(2))
                .cuadrado(true)
                .asientos(List.of())
                .build();
        when(reporteService.obtenerLibroDiario(null, null)).thenReturn(vacio);
        when(reporteService.obtenerLibroDiario(HASTA, DESDE))
                .thenThrow(new BusinessException("La fecha 'hasta' no puede ser anterior a la fecha 'desde'"));

        ResponseEntity<ResponseRest<LibroDiarioReporteDTO>> resp = reporteController.obtenerLibroDiario(null, null);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getData().getCantidadAsientos()).isZero();
        assertThat(resp.getBody().getData().getAsientos()).isEmpty();
        assertThatThrownBy(() -> reporteController.obtenerLibroDiario(HASTA, DESDE))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("hasta");
    }

    @Test
    @DisplayName("registro de huéspedes responde 200 con la lista consolidada")
    void obtenerRegistroHuespedes() {
        HuespedReporteDTO huesped = HuespedReporteDTO.builder()
                .reservaId(5L)
                .huespedId(7L)
                .numeroDocumento("0912345678")
                .nombres("Ana")
                .apellidos("Torres")
                .habitacionCodigo("101")
                .fechaEntrada(LocalDate.of(2026, 12, 10))
                .fechaSalida(LocalDate.of(2026, 12, 12))
                .estadoReserva(EstadoReserva.FINALIZADA)
                .build();
        when(reporteService.obtenerRegistroHuespedes(DESDE, HASTA)).thenReturn(List.of(huesped));

        ResponseEntity<ResponseRest<List<HuespedReporteDTO>>> resp =
                reporteController.obtenerRegistroHuespedes(DESDE, HASTA);

        verify(reporteService).obtenerRegistroHuespedes(DESDE, HASTA);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getMessage()).isEqualTo("Registro de huéspedes consultado exitosamente");
        assertThat(resp.getBody().getData()).containsExactly(huesped);
    }

    @Test
    @DisplayName("ocupación responde 200 con porcentajes global y por habitación")
    void obtenerOcupacion() {
        OcupacionReporteDTO ocupacion = OcupacionReporteDTO.builder()
                .desde(DESDE)
                .hasta(LocalDate.of(2026, 12, 4))
                .diasEvaluados(4)
                .totalHabitaciones(2)
                .habitacionesOperativas(1)
                .habitacionesFueraDeServicio(1)
                .habitacionesConReservas(1)
                .nochesDisponibles(4)
                .nochesOcupadas(3)
                .porcentajeOcupacion(new BigDecimal("75.00"))
                .detalleHabitaciones(List.of(HabitacionOcupacionDTO.builder()
                        .habitacionId(1L).codigo("101").estado(EstadoHabitacion.OPERATIVA)
                        .cantidadReservas(1).nochesOcupadas(3).porcentajeOcupacion(new BigDecimal("75.00"))
                        .build()))
                .build();
        LocalDate hasta = LocalDate.of(2026, 12, 4);
        when(reporteService.obtenerOcupacion(DESDE, hasta)).thenReturn(ocupacion);

        ResponseEntity<ResponseRest<OcupacionReporteDTO>> resp = reporteController.obtenerOcupacion(DESDE, hasta);

        verify(reporteService).obtenerOcupacion(DESDE, hasta);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getMessage()).isEqualTo("Reporte de ocupación generado exitosamente");
        OcupacionReporteDTO data = resp.getBody().getData();
        assertThat(data.getPorcentajeOcupacion()).isEqualByComparingTo("75.00");
        assertThat(data.getNochesOcupadas()).isEqualTo(3);
        assertThat(data.getDetalleHabitaciones()).hasSize(1);
        assertThat(data.getDetalleHabitaciones().get(0).getCodigo()).isEqualTo("101");
        assertThat(data.getDetalleHabitaciones().get(0).getPorcentajeOcupacion()).isEqualByComparingTo("75.00");
    }

    @Test
    @DisplayName("ocupación propaga la BusinessException si el rango es inválido")
    void obtenerOcupacionRangoInvalido() {
        when(reporteService.obtenerOcupacion(HASTA, DESDE))
                .thenThrow(new BusinessException("La fecha 'hasta' no puede ser anterior a la fecha 'desde'"));

        assertThatThrownBy(() -> reporteController.obtenerOcupacion(HASTA, DESDE))
                .isInstanceOf(BusinessException.class);
    }
}
