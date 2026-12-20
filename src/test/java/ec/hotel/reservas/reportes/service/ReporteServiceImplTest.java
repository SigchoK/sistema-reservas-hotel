package ec.hotel.reservas.reportes.service;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.configuracion.model.CuentaContable;
import ec.hotel.reservas.configuracion.model.TipoCuenta;
import ec.hotel.reservas.finanzas.model.AsientoContable;
import ec.hotel.reservas.finanzas.model.LineaAsiento;
import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.model.Habitacion;
import ec.hotel.reservas.habitaciones.model.Huesped;
import ec.hotel.reservas.habitaciones.model.Reserva;
import ec.hotel.reservas.habitaciones.model.ReservaHuesped;
import ec.hotel.reservas.reportes.dto.HuespedReporteDTO;
import ec.hotel.reservas.reportes.dto.LibroDiarioReporteDTO;
import ec.hotel.reservas.reportes.dto.OcupacionReporteDTO;
import ec.hotel.reservas.reportes.repository.ReporteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReporteServiceImplTest {

    @Mock
    private ReporteRepository reporteRepository;

    @InjectMocks
    private ReporteServiceImpl reporteService;

    @Test
    void obtenerLibroDiario_calculaTotalesYCuadreCorrectamente() {
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 31);

        CuentaContable caja = CuentaContable.builder()
                .id(1L).codigo("1.1.01").nombre("Caja").tipo(TipoCuenta.ACTIVO).activa(true).build();
        CuentaContable ingresos = CuentaContable.builder()
                .id(2L).codigo("4.1.01").nombre("Ingresos por alojamiento").tipo(TipoCuenta.INGRESO).activa(true).build();

        AsientoContable asiento = AsientoContable.builder()
                .id(10L)
                .fecha(LocalDate.of(2026, 12, 15))
                .glosa("Pago reserva #1")
                .build();
        LineaAsiento lineaDebe = LineaAsiento.alDebe(caja, new BigDecimal("120.00"));
        lineaDebe.setId(1L);
        LineaAsiento lineaHaber = LineaAsiento.alHaber(ingresos, new BigDecimal("120.00"));
        lineaHaber.setId(2L);
        asiento.agregarLinea(lineaDebe);
        asiento.agregarLinea(lineaHaber);

        when(reporteRepository.buscarAsientosParaLibroDiario(desde, hasta)).thenReturn(List.of(asiento));

        LibroDiarioReporteDTO resultado = reporteService.obtenerLibroDiario(desde, hasta);

        assertThat(resultado.getCantidadAsientos()).isEqualTo(1);
        assertThat(resultado.getTotalDebe()).isEqualByComparingTo("120.00");
        assertThat(resultado.getTotalHaber()).isEqualByComparingTo("120.00");
        assertThat(resultado.isCuadrado()).isTrue();
        assertThat(resultado.getAsientos().get(0).getLineas()).hasSize(2);
    }

    @Test
    void obtenerLibroDiario_lanzaExcepcionCuandoHastaEsAnteriorADesde() {
        LocalDate desde = LocalDate.of(2026, 12, 20);
        LocalDate hasta = LocalDate.of(2026, 12, 10);

        assertThatThrownBy(() -> reporteService.obtenerLibroDiario(desde, hasta))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void obtenerRegistroHuespedes_devuelveDatosConsolidados() {
        Habitacion habitacion = Habitacion.builder()
                .id(3L).codigo("101").tipo("DOBLE").capacidad(2)
                .tarifa(new BigDecimal("60.00")).estado(EstadoHabitacion.OPERATIVA).build();
        Reserva reserva = Reserva.builder()
                .id(5L).habitacion(habitacion)
                .fechaEntrada(LocalDate.of(2026, 12, 10))
                .fechaSalida(LocalDate.of(2026, 12, 12))
                .cantidadHuespedes(1)
                .tarifaPactada(new BigDecimal("60.00"))
                .estado(EstadoReserva.FINALIZADA).build();
        Huesped huesped = Huesped.builder()
                .id(7L).tipoDocumento("CEDULA").numeroDocumento("0912345678")
                .nombres("Ana").apellidos("Torres").build();

        ReservaHuesped rh = new ReservaHuesped(reserva, huesped);
        OffsetDateTime ingreso = OffsetDateTime.of(2026, 12, 10, 14, 0, 0, 0, ZoneOffset.ofHours(-5));
        OffsetDateTime salida = OffsetDateTime.of(2026, 12, 12, 11, 0, 0, 0, ZoneOffset.ofHours(-5));
        rh.setIngresoReal(ingreso);
        rh.setSalidaReal(salida);

        when(reporteRepository.buscarHuespedesConReserva(null, null)).thenReturn(List.of(rh));

        List<HuespedReporteDTO> resultado = reporteService.obtenerRegistroHuespedes(null, null);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getNumeroDocumento()).isEqualTo("0912345678");
        assertThat(resultado.get(0).getHabitacionCodigo()).isEqualTo("101");
        assertThat(resultado.get(0).getIngresoReal()).isEqualTo(ingreso);
        assertThat(resultado.get(0).getSalidaReal()).isEqualTo(salida);
    }

    @Test
    void obtenerOcupacion_calculaNochesYPorcentajesCorrectamente() {
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 4); // 4 días evaluados

        Habitacion hab101 = Habitacion.builder()
                .id(1L).codigo("101").tipo("SIMPLE").capacidad(1)
                .tarifa(new BigDecimal("40.00")).estado(EstadoHabitacion.OPERATIVA).build();
        Habitacion hab102 = Habitacion.builder()
                .id(2L).codigo("102").tipo("DOBLE").capacidad(2)
                .tarifa(new BigDecimal("60.00")).estado(EstadoHabitacion.FUERA_DE_SERVICIO).build();

        Reserva reserva = Reserva.builder()
                .id(1L).habitacion(hab101)
                .fechaEntrada(LocalDate.of(2026, 12, 2))
                .fechaSalida(LocalDate.of(2026, 12, 4)) // 2 noches dentro del rango
                .cantidadHuespedes(1)
                .tarifaPactada(new BigDecimal("40.00"))
                .estado(EstadoReserva.CONFIRMADA).build();

        when(reporteRepository.listarHabitaciones()).thenReturn(List.of(hab101, hab102));
        when(reporteRepository.buscarReservasParaOcupacion(eq(desde), eq(hasta), anyCollection()))
                .thenReturn(List.of(reserva));

        OcupacionReporteDTO resultado = reporteService.obtenerOcupacion(desde, hasta);

        assertThat(resultado.getDiasEvaluados()).isEqualTo(4);
        assertThat(resultado.getTotalHabitaciones()).isEqualTo(2);
        assertThat(resultado.getHabitacionesOperativas()).isEqualTo(1);
        assertThat(resultado.getHabitacionesFueraDeServicio()).isEqualTo(1);
        assertThat(resultado.getNochesDisponibles()).isEqualTo(4);
        assertThat(resultado.getNochesOcupadas()).isEqualTo(2);
        assertThat(resultado.getPorcentajeOcupacion()).isEqualByComparingTo("50.00");
    }

    @Test
    void obtenerOcupacion_lanzaExcepcionSiFechasInvalidas() {
        LocalDate desde = LocalDate.of(2026, 12, 15);
        LocalDate hasta = LocalDate.of(2026, 12, 10);

        assertThatThrownBy(() -> reporteService.obtenerOcupacion(desde, hasta))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> reporteService.obtenerOcupacion(null, hasta))
                .isInstanceOf(BusinessException.class);
    }
}