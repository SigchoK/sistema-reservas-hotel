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
import ec.hotel.reservas.reportes.dto.AsientoLibroDiarioDTO;
import ec.hotel.reservas.reportes.dto.HabitacionOcupacionDTO;
import ec.hotel.reservas.reportes.dto.HuespedReporteDTO;
import ec.hotel.reservas.reportes.dto.LibroDiarioReporteDTO;
import ec.hotel.reservas.reportes.dto.LineaLibroDiarioDTO;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReporteServiceImplTest {

    private static final CuentaContable CAJA = CuentaContable.builder()
            .id(1L).codigo("1.1.01").nombre("Caja").tipo(TipoCuenta.ACTIVO).activa(true).build();
    private static final CuentaContable INGRESO = CuentaContable.builder()
            .id(2L).codigo("4.1.01").nombre("Ingresos por alojamiento").tipo(TipoCuenta.INGRESO).activa(true).build();
    private static final CuentaContable GASTO = CuentaContable.builder()
            .id(3L).codigo("5.1.01").nombre("Gastos de limpieza").tipo(TipoCuenta.GASTO).activa(true).build();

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

    @Test
    void obtenerOcupacion_lanzaExcepcionSiHastaEsNulo() {
        assertThatThrownBy(() -> reporteService.obtenerOcupacion(LocalDate.of(2026, 12, 1), null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("obligatorias");
        verifyNoInteractions(reporteRepository);
    }

    @Test
    void obtenerOcupacion_noDuplicaNochesEnIntervalosSolapados() {
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 10); // 10 días evaluados
        Habitacion hab101 = habitacion(1L, "101", EstadoHabitacion.OPERATIVA);

        // 02-06 y 04-08 se solapan, 03-05 queda contenido: unión 02-08 = 6 noches; 09-10 suma 1 noche aparte.
        List<Reserva> reservas = List.of(
                reserva(1L, hab101, LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 8)),
                reserva(2L, hab101, LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 6)),
                reserva(3L, hab101, LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 5)),
                reserva(4L, hab101, LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 10)));
        when(reporteRepository.listarHabitaciones()).thenReturn(List.of(hab101));
        when(reporteRepository.buscarReservasParaOcupacion(eq(desde), eq(hasta), anyCollection()))
                .thenReturn(reservas);

        OcupacionReporteDTO resultado = reporteService.obtenerOcupacion(desde, hasta);

        assertThat(resultado.getNochesOcupadas()).isEqualTo(7);
        assertThat(resultado.getNochesDisponibles()).isEqualTo(10);
        assertThat(resultado.getPorcentajeOcupacion()).isEqualByComparingTo("70.00");
        assertThat(resultado.getHabitacionesConReservas()).isEqualTo(1);
        HabitacionOcupacionDTO detalle = resultado.getDetalleHabitaciones().get(0);
        assertThat(detalle.getCantidadReservas()).isEqualTo(4);
        assertThat(detalle.getNochesOcupadas()).isEqualTo(7);
        assertThat(detalle.getPorcentajeOcupacion()).isEqualByComparingTo("70.00");
    }

    @Test
    void obtenerOcupacion_unificaReservasContiguasYRecortaAlRango() {
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 4); // 4 días evaluados, fin exclusivo 12-05
        Habitacion hab101 = habitacion(1L, "101", EstadoHabitacion.OPERATIVA);
        Habitacion hab102 = habitacion(2L, "102", EstadoHabitacion.OPERATIVA);

        when(reporteRepository.listarHabitaciones()).thenReturn(List.of(hab101, hab102));
        when(reporteRepository.buscarReservasParaOcupacion(eq(desde), eq(hasta), anyCollection()))
                .thenReturn(List.of(
                        // Contiguas: la salida de una coincide con la entrada de la otra; la segunda se recorta al rango.
                        reserva(1L, hab101, LocalDate.of(2026, 11, 29), LocalDate.of(2026, 12, 3)),
                        reserva(2L, hab101, LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 9)),
                        // Empieza antes y termina dentro: solo cuentan 12-01 y 12-02.
                        reserva(3L, hab102, LocalDate.of(2026, 11, 25), LocalDate.of(2026, 12, 3))));

        OcupacionReporteDTO resultado = reporteService.obtenerOcupacion(desde, hasta);

        assertThat(resultado.getDetalleHabitaciones())
                .extracting(HabitacionOcupacionDTO::getNochesOcupadas)
                .containsExactly(4L, 2L);
        assertThat(resultado.getDetalleHabitaciones().get(0).getPorcentajeOcupacion()).isEqualByComparingTo("100.00");
        assertThat(resultado.getDetalleHabitaciones().get(1).getPorcentajeOcupacion()).isEqualByComparingTo("50.00");
        assertThat(resultado.getNochesOcupadas()).isEqualTo(6);
        assertThat(resultado.getNochesDisponibles()).isEqualTo(8);
        assertThat(resultado.getPorcentajeOcupacion()).isEqualByComparingTo("75.00");
    }

    @Test
    void obtenerOcupacion_ignoraReservasSinNochesDentroDelRango() {
        LocalDate desde = LocalDate.of(2026, 12, 5);
        LocalDate hasta = LocalDate.of(2026, 12, 6);
        Habitacion hab101 = habitacion(1L, "101", EstadoHabitacion.OPERATIVA);

        when(reporteRepository.listarHabitaciones()).thenReturn(List.of(hab101));
        when(reporteRepository.buscarReservasParaOcupacion(eq(desde), eq(hasta), anyCollection()))
                .thenReturn(List.of(reserva(1L, hab101, LocalDate.of(2026, 12, 1), desde)));

        OcupacionReporteDTO resultado = reporteService.obtenerOcupacion(desde, hasta);

        assertThat(resultado.getHabitacionesConReservas()).isEqualTo(1);
        assertThat(resultado.getNochesOcupadas()).isZero();
        assertThat(resultado.getPorcentajeOcupacion()).isEqualByComparingTo("0.00");
        assertThat(resultado.getDetalleHabitaciones().get(0).getPorcentajeOcupacion()).isEqualByComparingTo("0.00");
    }

    @Test
    void obtenerOcupacion_devuelveCeroSiTodasLasHabitacionesEstanFueraDeServicio() {
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 2);
        Habitacion hab101 = habitacion(1L, "101", EstadoHabitacion.FUERA_DE_SERVICIO);
        Habitacion hab102 = habitacion(2L, "102", EstadoHabitacion.FUERA_DE_SERVICIO);

        when(reporteRepository.listarHabitaciones()).thenReturn(List.of(hab101, hab102));
        when(reporteRepository.buscarReservasParaOcupacion(eq(desde), eq(hasta), anyCollection()))
                .thenReturn(List.of(reserva(1L, hab101, desde, hasta)));

        OcupacionReporteDTO resultado = reporteService.obtenerOcupacion(desde, hasta);

        assertThat(resultado.getHabitacionesOperativas()).isZero();
        assertThat(resultado.getHabitacionesFueraDeServicio()).isEqualTo(2);
        assertThat(resultado.getNochesDisponibles()).isZero();
        assertThat(resultado.getNochesOcupadas()).isEqualTo(1);
        // Sin noches disponibles el porcentaje global no se divide entre cero: se informa 0.00.
        assertThat(resultado.getPorcentajeOcupacion()).isEqualByComparingTo("0.00");
        assertThat(resultado.getDetalleHabitaciones().get(0).getPorcentajeOcupacion()).isEqualByComparingTo("50.00");
        assertThat(resultado.getDetalleHabitaciones().get(1).getEstado()).isEqualTo(EstadoHabitacion.FUERA_DE_SERVICIO);
    }

    @Test
    void obtenerOcupacion_rangoSinDatosDevuelveTotalesEnCero() {
        LocalDate desde = LocalDate.of(2027, 1, 1);
        LocalDate hasta = LocalDate.of(2027, 1, 7);
        Habitacion hab101 = habitacion(1L, "101", EstadoHabitacion.OPERATIVA);

        when(reporteRepository.listarHabitaciones()).thenReturn(List.of(hab101));
        when(reporteRepository.buscarReservasParaOcupacion(eq(desde), eq(hasta), anyCollection()))
                .thenReturn(List.of());

        OcupacionReporteDTO resultado = reporteService.obtenerOcupacion(desde, hasta);

        assertThat(resultado.getDiasEvaluados()).isEqualTo(7);
        assertThat(resultado.getNochesDisponibles()).isEqualTo(7);
        assertThat(resultado.getNochesOcupadas()).isZero();
        assertThat(resultado.getHabitacionesConReservas()).isZero();
        assertThat(resultado.getPorcentajeOcupacion()).isEqualByComparingTo("0.00");
        assertThat(resultado.getDetalleHabitaciones().get(0).getCantidadReservas()).isZero();
    }

    @Test
    void obtenerOcupacion_sinHabitacionesDevuelveReporteVacio() {
        LocalDate dia = LocalDate.of(2026, 12, 1);
        when(reporteRepository.listarHabitaciones()).thenReturn(List.of());
        when(reporteRepository.buscarReservasParaOcupacion(eq(dia), eq(dia), anyCollection())).thenReturn(List.of());

        OcupacionReporteDTO resultado = reporteService.obtenerOcupacion(dia, dia);

        assertThat(resultado.getDiasEvaluados()).isEqualTo(1);
        assertThat(resultado.getTotalHabitaciones()).isZero();
        assertThat(resultado.getNochesDisponibles()).isZero();
        assertThat(resultado.getPorcentajeOcupacion()).isEqualByComparingTo("0.00");
        assertThat(resultado.getDetalleHabitaciones()).isEmpty();
    }

    @Test
    void obtenerOcupacion_redondeaPorcentajeHalfUpADosDecimales() {
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 3); // 3 días evaluados
        Habitacion hab101 = habitacion(1L, "101", EstadoHabitacion.OPERATIVA);
        Habitacion hab102 = habitacion(2L, "102", EstadoHabitacion.OPERATIVA);

        when(reporteRepository.listarHabitaciones()).thenReturn(List.of(hab101, hab102));
        when(reporteRepository.buscarReservasParaOcupacion(eq(desde), eq(hasta), anyCollection()))
                .thenReturn(List.of(
                        reserva(1L, hab101, desde, LocalDate.of(2026, 12, 2)),   // 1 de 3 noches
                        reserva(2L, hab102, desde, LocalDate.of(2026, 12, 3)))); // 2 de 3 noches

        OcupacionReporteDTO resultado = reporteService.obtenerOcupacion(desde, hasta);

        assertThat(resultado.getDetalleHabitaciones().get(0).getPorcentajeOcupacion()).isEqualByComparingTo("33.33");
        assertThat(resultado.getDetalleHabitaciones().get(1).getPorcentajeOcupacion()).isEqualByComparingTo("66.67");
        assertThat(resultado.getPorcentajeOcupacion()).isEqualByComparingTo("50.00");
        assertThat(resultado.getPorcentajeOcupacion().scale()).isEqualTo(2);
    }

    @Test
    void obtenerLibroDiario_rangoSinAsientosDevuelveTotalesEnCeroYCuadrado() {
        when(reporteRepository.buscarAsientosParaLibroDiario(null, null)).thenReturn(List.of());

        LibroDiarioReporteDTO resultado = reporteService.obtenerLibroDiario(null, null);

        assertThat(resultado.getCantidadAsientos()).isZero();
        assertThat(resultado.getTotalDebe()).isEqualByComparingTo("0.00");
        assertThat(resultado.getTotalHaber()).isEqualByComparingTo("0.00");
        assertThat(resultado.getTotalDebe().scale()).isEqualTo(2);
        assertThat(resultado.isCuadrado()).isTrue();
        assertThat(resultado.getAsientos()).isEmpty();
    }

    @Test
    void obtenerLibroDiario_sumaVariosAsientosYOrdenaLineasPorId() {
        AsientoContable primero = asiento(10L, LocalDate.of(2026, 12, 5), "120.00");
        AsientoContable segundo = AsientoContable.builder().id(11L).fecha(LocalDate.of(2026, 12, 6))
                .glosa("Egreso: limpieza").build();
        LineaAsiento sinId = LineaAsiento.alHaber(CAJA, new BigDecimal("30.255"));
        LineaAsiento conId = LineaAsiento.alDebe(GASTO, new BigDecimal("30.255"));
        conId.setId(5L);
        segundo.agregarLinea(sinId);
        segundo.agregarLinea(conId);
        when(reporteRepository.buscarAsientosParaLibroDiario(null, null)).thenReturn(List.of(primero, segundo));

        LibroDiarioReporteDTO resultado = reporteService.obtenerLibroDiario(null, null);

        assertThat(resultado.getCantidadAsientos()).isEqualTo(2);
        assertThat(resultado.getTotalDebe()).isEqualByComparingTo("150.26");
        assertThat(resultado.getTotalHaber()).isEqualByComparingTo("150.26");
        assertThat(resultado.isCuadrado()).isTrue();
        // Las líneas sin id quedan al final y los montos se redondean a 2 decimales.
        assertThat(resultado.getAsientos().get(1).getLineas())
                .extracting(LineaLibroDiarioDTO::getLineaId)
                .containsExactly(5L, null);
        assertThat(resultado.getAsientos().get(1).getLineas().get(0).getDebe()).isEqualByComparingTo("30.26");
        assertThat(resultado.getAsientos().get(1).getLineas().get(0).getCuentaCodigo()).isEqualTo("5.1.01");
    }

    @Test
    void obtenerLibroDiario_marcaDescuadradoSiAlgunAsientoNoCuadra() {
        AsientoContable cuadrado = asiento(10L, LocalDate.of(2026, 12, 5), "100.00");
        AsientoContable descuadrado = AsientoContable.builder().id(11L).fecha(LocalDate.of(2026, 12, 6))
                .glosa("Asiento incompleto").build();
        descuadrado.agregarLinea(LineaAsiento.alDebe(CAJA, new BigDecimal("40.00")));
        when(reporteRepository.buscarAsientosParaLibroDiario(null, null)).thenReturn(List.of(cuadrado, descuadrado));

        LibroDiarioReporteDTO resultado = reporteService.obtenerLibroDiario(null, null);

        assertThat(resultado.getTotalDebe()).isEqualByComparingTo("140.00");
        assertThat(resultado.getTotalHaber()).isEqualByComparingTo("100.00");
        assertThat(resultado.isCuadrado()).isFalse();
        assertThat(resultado.getAsientos()).extracting(AsientoLibroDiarioDTO::isCuadrado).containsExactly(true, false);
    }

    @Test
    void obtenerLibroDiario_marcaDescuadradoSiUnAsientoNoTieneLineas() {
        // Un asiento sin líneas no está cuadrado aunque sus totales sean 0.
        AsientoContable vacio = AsientoContable.builder().id(12L).fecha(LocalDate.of(2026, 12, 7))
                .glosa("Sin líneas").build();
        when(reporteRepository.buscarAsientosParaLibroDiario(null, null)).thenReturn(List.of(vacio));

        LibroDiarioReporteDTO resultado = reporteService.obtenerLibroDiario(null, null);

        assertThat(resultado.getTotalDebe()).isEqualByComparingTo(resultado.getTotalHaber());
        assertThat(resultado.isCuadrado()).isFalse();
    }

    @Test
    void obtenerRegistroHuespedes_lanzaExcepcionSiRangoInvalido() {
        assertThatThrownBy(() -> reporteService.obtenerRegistroHuespedes(
                LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 10)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("hasta");
        verifyNoInteractions(reporteRepository);
    }

    @Test
    void obtenerRegistroHuespedes_rangoSinDatosDevuelveListaVacia() {
        LocalDate desde = LocalDate.of(2027, 1, 1);
        LocalDate hasta = LocalDate.of(2027, 1, 31);
        when(reporteRepository.buscarHuespedesConReserva(desde, hasta)).thenReturn(List.of());

        assertThat(reporteService.obtenerRegistroHuespedes(desde, hasta)).isEmpty();
    }

    private static Habitacion habitacion(Long id, String codigo, EstadoHabitacion estado) {
        return Habitacion.builder()
                .id(id).codigo(codigo).tipo("DOBLE").capacidad(2)
                .tarifa(new BigDecimal("60.00")).estado(estado).build();
    }

    private static Reserva reserva(Long id, Habitacion habitacion, LocalDate entrada, LocalDate salida) {
        return Reserva.builder()
                .id(id).habitacion(habitacion)
                .fechaEntrada(entrada)
                .fechaSalida(salida)
                .cantidadHuespedes(1)
                .tarifaPactada(new BigDecimal("60.00"))
                .estado(EstadoReserva.CONFIRMADA).build();
    }

    private static AsientoContable asiento(Long id, LocalDate fecha, String monto) {
        AsientoContable asiento = AsientoContable.builder().id(id).fecha(fecha).glosa("Pago reserva #" + id).build();
        LineaAsiento debe = LineaAsiento.alDebe(CAJA, new BigDecimal(monto));
        debe.setId(id * 10);
        LineaAsiento haber = LineaAsiento.alHaber(INGRESO, new BigDecimal(monto));
        haber.setId(id * 10 + 1);
        asiento.agregarLinea(debe);
        asiento.agregarLinea(haber);
        return asiento;
    }
}