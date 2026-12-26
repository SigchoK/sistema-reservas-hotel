package ec.hotel.reservas.finanzas.service;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.configuracion.model.CuentaContable;
import ec.hotel.reservas.configuracion.model.TipoCuenta;
import ec.hotel.reservas.configuracion.repository.CuentaContableRepository;
import ec.hotel.reservas.finanzas.dto.EgresoRequest;
import ec.hotel.reservas.finanzas.dto.EgresoResponse;
import ec.hotel.reservas.finanzas.dto.IngresoResponse;
import ec.hotel.reservas.finanzas.model.AsientoContable;
import ec.hotel.reservas.finanzas.model.Egreso;
import ec.hotel.reservas.finanzas.model.Ingreso;
import ec.hotel.reservas.finanzas.model.LineaAsiento;
import ec.hotel.reservas.finanzas.repository.AsientoContableRepository;
import ec.hotel.reservas.finanzas.repository.EgresoRepository;
import ec.hotel.reservas.finanzas.repository.IngresoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinanzasServiceImplTest {

    private static final Pageable PAGINA = PageRequest.of(0, 10);
    private static final LocalDate FECHA = LocalDate.of(2026, 12, 10);

    @Mock
    private IngresoRepository ingresoRepository;

    @Mock
    private EgresoRepository egresoRepository;

    @Mock
    private AsientoContableRepository asientoContableRepository;

    @Mock
    private CuentaContableRepository cuentaContableRepository;

    @InjectMocks
    private FinanzasServiceImpl finanzasService;

    private static CuentaContable cuenta(Long id, String codigo, TipoCuenta tipo, boolean activa) {
        return CuentaContable.builder()
                .id(id)
                .codigo(codigo)
                .nombre("Cuenta " + codigo)
                .tipo(tipo)
                .activa(activa)
                .build();
    }

    private static CuentaContable caja() {
        return cuenta(3L, FinanzasServiceImpl.CODIGO_CUENTA_CAJA, TipoCuenta.ACTIVO, true);
    }

    private static CuentaContable ingresoHospedaje() {
        return cuenta(6L, FinanzasServiceImpl.CODIGO_CUENTA_INGRESO_HOSPEDAJE, TipoCuenta.INGRESO, true);
    }

    private static CuentaContable gasto() {
        return cuenta(8L, "5.1.01", TipoCuenta.GASTO, true);
    }

    private static EgresoRequest egresoRequest(String monto, Long cuentaId) {
        return new EgresoRequest("  Mantenimiento de instalaciones ", new BigDecimal(monto), FECHA, cuentaId);
    }

    private void simularGuardadoAsiento() {
        when(asientoContableRepository.save(any(AsientoContable.class))).thenAnswer(inv -> {
            AsientoContable asiento = inv.getArgument(0);
            asiento.setId(50L);
            return asiento;
        });
    }

    @Nested
    @DisplayName("registrarEgreso")
    class RegistrarEgreso {

        @Test
        @DisplayName("guarda el egreso con un asiento cuadrado: debe en la cuenta de gasto y haber en Caja")
        void registraEgresoConAsientoCuadrado() {
            when(cuentaContableRepository.findById(8L)).thenReturn(Optional.of(gasto()));
            when(cuentaContableRepository.findByCodigo(FinanzasServiceImpl.CODIGO_CUENTA_CAJA))
                    .thenReturn(Optional.of(caja()));
            simularGuardadoAsiento();
            when(egresoRepository.save(any(Egreso.class))).thenAnswer(inv -> {
                Egreso egreso = inv.getArgument(0);
                egreso.setId(1L);
                return egreso;
            });

            EgresoResponse respuesta = finanzasService.registrarEgreso(egresoRequest("150.00", 8L));

            ArgumentCaptor<AsientoContable> captor = ArgumentCaptor.forClass(AsientoContable.class);
            verify(asientoContableRepository).save(captor.capture());
            AsientoContable asiento = captor.getValue();
            assertThat(asiento.estaCuadrado()).isTrue();
            assertThat(asiento.getFecha()).isEqualTo(FECHA);
            assertThat(asiento.getGlosa()).isEqualTo("Egreso: Mantenimiento de instalaciones");
            assertThat(asiento.getLineas()).hasSize(2);
            LineaAsiento lineaDebe = asiento.getLineas().get(0);
            LineaAsiento lineaHaber = asiento.getLineas().get(1);
            assertThat(lineaDebe.getCuenta().getCodigo()).isEqualTo("5.1.01");
            assertThat(lineaDebe.getDebe()).isEqualByComparingTo("150.00");
            assertThat(lineaHaber.getCuenta().getCodigo()).isEqualTo(FinanzasServiceImpl.CODIGO_CUENTA_CAJA);
            assertThat(lineaHaber.getHaber()).isEqualByComparingTo("150.00");

            assertThat(respuesta.id()).isEqualTo(1L);
            assertThat(respuesta.concepto()).isEqualTo("Mantenimiento de instalaciones");
            assertThat(respuesta.monto()).isEqualByComparingTo("150.00");
            assertThat(respuesta.cuentaId()).isEqualTo(8L);
            assertThat(respuesta.asientoId()).isEqualTo(50L);
        }

        @Test
        @DisplayName("lanza ResourceNotFoundException (404) si la cuenta no existe")
        void rechazaCuentaInexistente() {
            when(cuentaContableRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> finanzasService.registrarEgreso(egresoRequest("150.00", 99L)))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("99");
            verifyNoInteractions(asientoContableRepository, egresoRepository);
        }

        @Test
        @DisplayName("lanza BusinessException (422) si la cuenta está inactiva")
        void rechazaCuentaInactiva() {
            when(cuentaContableRepository.findById(8L))
                    .thenReturn(Optional.of(cuenta(8L, "5.1.01", TipoCuenta.GASTO, false)));

            assertThatThrownBy(() -> finanzasService.registrarEgreso(egresoRequest("150.00", 8L)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("inactiva");
            verifyNoInteractions(asientoContableRepository, egresoRepository);
        }

        @Test
        @DisplayName("lanza BusinessException (422) si la cuenta no es de tipo GASTO")
        void rechazaCuentaQueNoEsGasto() {
            when(cuentaContableRepository.findById(3L)).thenReturn(Optional.of(caja()));

            assertThatThrownBy(() -> finanzasService.registrarEgreso(egresoRequest("150.00", 3L)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("GASTO");
            verifyNoInteractions(asientoContableRepository, egresoRepository);
        }

        @Test
        @DisplayName("lanza BusinessException (422) si la cuenta de Caja de contrapartida está inactiva")
        void rechazaCajaInactiva() {
            when(cuentaContableRepository.findById(8L)).thenReturn(Optional.of(gasto()));
            when(cuentaContableRepository.findByCodigo(FinanzasServiceImpl.CODIGO_CUENTA_CAJA))
                    .thenReturn(Optional.of(cuenta(3L, FinanzasServiceImpl.CODIGO_CUENTA_CAJA, TipoCuenta.ACTIVO, false)));

            assertThatThrownBy(() -> finanzasService.registrarEgreso(egresoRequest("150.00", 8L)))
                    .isInstanceOf(BusinessException.class);
            verifyNoInteractions(asientoContableRepository, egresoRepository);
        }

        @Test
        @DisplayName("lanza BusinessException (422) si el monto no es mayor a 0")
        void rechazaMontoInvalido() {
            assertThatThrownBy(() -> finanzasService.registrarEgreso(egresoRequest("0.00", 8L)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("monto");
            verifyNoInteractions(cuentaContableRepository, asientoContableRepository, egresoRepository);
        }

        @Test
        @DisplayName("lanza BusinessException (422) si la fecha es nula")
        void rechazaFechaNula() {
            EgresoRequest sinFecha = new EgresoRequest("Limpieza", new BigDecimal("40.00"), null, 8L);

            assertThatThrownBy(() -> finanzasService.registrarEgreso(sinFecha))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("fecha");
            verifyNoInteractions(cuentaContableRepository, asientoContableRepository, egresoRepository);
        }

        @Test
        @DisplayName("lanza ResourceNotFoundException (404) si no existe la cuenta de Caja de contrapartida")
        void rechazaCajaInexistente() {
            when(cuentaContableRepository.findById(8L)).thenReturn(Optional.of(gasto()));
            when(cuentaContableRepository.findByCodigo(FinanzasServiceImpl.CODIGO_CUENTA_CAJA))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> finanzasService.registrarEgreso(egresoRequest("150.00", 8L)))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining(FinanzasServiceImpl.CODIGO_CUENTA_CAJA);
            verifyNoInteractions(asientoContableRepository, egresoRepository);
        }

        @Test
        @DisplayName("conserva los decimales del monto en ambas líneas del asiento")
        void registraMontoConDecimales() {
            when(cuentaContableRepository.findById(8L)).thenReturn(Optional.of(gasto()));
            when(cuentaContableRepository.findByCodigo(FinanzasServiceImpl.CODIGO_CUENTA_CAJA))
                    .thenReturn(Optional.of(caja()));
            simularGuardadoAsiento();
            when(egresoRepository.save(any(Egreso.class))).thenAnswer(inv -> inv.getArgument(0));

            finanzasService.registrarEgreso(egresoRequest("1234.56", 8L));

            ArgumentCaptor<AsientoContable> captor = ArgumentCaptor.forClass(AsientoContable.class);
            verify(asientoContableRepository).save(captor.capture());
            assertThat(captor.getValue().totalDebe()).isEqualByComparingTo("1234.56");
            assertThat(captor.getValue().totalHaber()).isEqualByComparingTo("1234.56");
        }
    }

    @Nested
    @DisplayName("registrarIngresoPorPago")
    class RegistrarIngresoPorPago {

        @Test
        @DisplayName("guarda el ingreso con un asiento cuadrado: debe en la cuenta de activo y haber en Ingresos por Hospedaje")
        void registraIngresoConAsientoCuadrado() {
            when(ingresoRepository.existsByPagoId(20L)).thenReturn(false);
            when(cuentaContableRepository.findById(3L)).thenReturn(Optional.of(caja()));
            when(cuentaContableRepository.findByCodigo(FinanzasServiceImpl.CODIGO_CUENTA_INGRESO_HOSPEDAJE))
                    .thenReturn(Optional.of(ingresoHospedaje()));
            simularGuardadoAsiento();
            when(ingresoRepository.save(any(Ingreso.class))).thenAnswer(inv -> {
                Ingreso ingreso = inv.getArgument(0);
                ingreso.setId(7L);
                return ingreso;
            });

            IngresoResponse respuesta = finanzasService.registrarIngresoPorPago(
                    20L, new BigDecimal("100.00"), 3L, FECHA, "  Pago factura 001-001-000000025 ");

            ArgumentCaptor<AsientoContable> captor = ArgumentCaptor.forClass(AsientoContable.class);
            verify(asientoContableRepository).save(captor.capture());
            AsientoContable asiento = captor.getValue();
            assertThat(asiento.estaCuadrado()).isTrue();
            assertThat(asiento.getGlosa()).isEqualTo("Pago factura 001-001-000000025");
            assertThat(asiento.getLineas().get(0).getCuenta().getCodigo())
                    .isEqualTo(FinanzasServiceImpl.CODIGO_CUENTA_CAJA);
            assertThat(asiento.getLineas().get(1).getCuenta().getCodigo())
                    .isEqualTo(FinanzasServiceImpl.CODIGO_CUENTA_INGRESO_HOSPEDAJE);

            assertThat(respuesta.id()).isEqualTo(7L);
            assertThat(respuesta.pagoId()).isEqualTo(20L);
            assertThat(respuesta.monto()).isEqualByComparingTo("100.00");
            assertThat(respuesta.cuentaId()).isEqualTo(3L);
            assertThat(respuesta.asientoId()).isEqualTo(50L);
        }

        @Test
        @DisplayName("genera una glosa por defecto cuando no se envía")
        void generaGlosaPorDefecto() {
            when(ingresoRepository.existsByPagoId(20L)).thenReturn(false);
            when(cuentaContableRepository.findById(3L)).thenReturn(Optional.of(caja()));
            when(cuentaContableRepository.findByCodigo(FinanzasServiceImpl.CODIGO_CUENTA_INGRESO_HOSPEDAJE))
                    .thenReturn(Optional.of(ingresoHospedaje()));
            simularGuardadoAsiento();
            when(ingresoRepository.save(any(Ingreso.class))).thenAnswer(inv -> inv.getArgument(0));

            finanzasService.registrarIngresoPorPago(20L, new BigDecimal("100.00"), 3L, FECHA, " ");

            ArgumentCaptor<AsientoContable> captor = ArgumentCaptor.forClass(AsientoContable.class);
            verify(asientoContableRepository).save(captor.capture());
            assertThat(captor.getValue().getGlosa()).isEqualTo("Ingreso por pago #20");
        }

        @Test
        @DisplayName("lanza ConflictException (409) si el pago ya generó un ingreso")
        void rechazaPagoDuplicado() {
            when(ingresoRepository.existsByPagoId(20L)).thenReturn(true);

            assertThatThrownBy(() -> finanzasService.registrarIngresoPorPago(
                    20L, new BigDecimal("100.00"), 3L, FECHA, null))
                    .isInstanceOf(ConflictException.class)
                    .hasMessageContaining("20");
            verifyNoInteractions(cuentaContableRepository, asientoContableRepository);
            verify(ingresoRepository, never()).save(any());
        }

        @Test
        @DisplayName("lanza ResourceNotFoundException (404) si la cuenta no existe")
        void rechazaCuentaInexistente() {
            when(ingresoRepository.existsByPagoId(20L)).thenReturn(false);
            when(cuentaContableRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> finanzasService.registrarIngresoPorPago(
                    20L, new BigDecimal("100.00"), 99L, FECHA, null))
                    .isInstanceOf(ResourceNotFoundException.class);
            verifyNoInteractions(asientoContableRepository);
            verify(ingresoRepository, never()).save(any());
        }

        @Test
        @DisplayName("lanza BusinessException (422) si la cuenta no es de tipo ACTIVO")
        void rechazaCuentaQueNoEsActivo() {
            when(ingresoRepository.existsByPagoId(20L)).thenReturn(false);
            when(cuentaContableRepository.findById(8L)).thenReturn(Optional.of(gasto()));

            assertThatThrownBy(() -> finanzasService.registrarIngresoPorPago(
                    20L, new BigDecimal("100.00"), 8L, FECHA, null))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("ACTIVO");
            verifyNoInteractions(asientoContableRepository);
        }

        @Test
        @DisplayName("lanza BusinessException (422) si el monto es nulo o no positivo")
        void rechazaMontoInvalido() {
            assertThatThrownBy(() -> finanzasService.registrarIngresoPorPago(
                    20L, new BigDecimal("-1.00"), 3L, FECHA, null))
                    .isInstanceOf(BusinessException.class);
            assertThatThrownBy(() -> finanzasService.registrarIngresoPorPago(20L, null, 3L, FECHA, null))
                    .isInstanceOf(BusinessException.class);
            verifyNoInteractions(cuentaContableRepository, asientoContableRepository, ingresoRepository);
        }

        @Test
        @DisplayName("lanza BusinessException (422) si faltan datos obligatorios")
        void rechazaDatosObligatoriosNulos() {
            BigDecimal monto = new BigDecimal("100.00");

            assertThatThrownBy(() -> finanzasService.registrarIngresoPorPago(null, monto, 3L, FECHA, null))
                    .isInstanceOf(BusinessException.class);
            assertThatThrownBy(() -> finanzasService.registrarIngresoPorPago(20L, monto, null, FECHA, null))
                    .isInstanceOf(BusinessException.class);
            assertThatThrownBy(() -> finanzasService.registrarIngresoPorPago(20L, monto, 3L, null, null))
                    .isInstanceOf(BusinessException.class);
            verifyNoInteractions(cuentaContableRepository, asientoContableRepository, ingresoRepository);
        }

        @Test
        @DisplayName("lanza ResourceNotFoundException (404) si no existe la cuenta de Ingresos por Hospedaje")
        void rechazaCuentaIngresoInexistente() {
            when(ingresoRepository.existsByPagoId(20L)).thenReturn(false);
            when(cuentaContableRepository.findById(3L)).thenReturn(Optional.of(caja()));
            when(cuentaContableRepository.findByCodigo(FinanzasServiceImpl.CODIGO_CUENTA_INGRESO_HOSPEDAJE))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> finanzasService.registrarIngresoPorPago(
                    20L, new BigDecimal("100.00"), 3L, FECHA, null))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining(FinanzasServiceImpl.CODIGO_CUENTA_INGRESO_HOSPEDAJE);
            verifyNoInteractions(asientoContableRepository);
            verify(ingresoRepository, never()).save(any());
        }

        @Test
        @DisplayName("lanza BusinessException (422) si la cuenta de destino está inactiva")
        void rechazaCuentaDestinoInactiva() {
            when(ingresoRepository.existsByPagoId(20L)).thenReturn(false);
            when(cuentaContableRepository.findById(3L))
                    .thenReturn(Optional.of(cuenta(3L, FinanzasServiceImpl.CODIGO_CUENTA_CAJA, TipoCuenta.ACTIVO, false)));

            assertThatThrownBy(() -> finanzasService.registrarIngresoPorPago(
                    20L, new BigDecimal("100.00"), 3L, FECHA, null))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("inactiva");
            verifyNoInteractions(asientoContableRepository);
        }

        @Test
        @DisplayName("lanza BusinessException (422) si la glosa supera los 250 caracteres")
        void rechazaGlosaDemasiadoLarga() {
            when(ingresoRepository.existsByPagoId(20L)).thenReturn(false);
            when(cuentaContableRepository.findById(3L)).thenReturn(Optional.of(caja()));
            when(cuentaContableRepository.findByCodigo(FinanzasServiceImpl.CODIGO_CUENTA_INGRESO_HOSPEDAJE))
                    .thenReturn(Optional.of(ingresoHospedaje()));

            assertThatThrownBy(() -> finanzasService.registrarIngresoPorPago(
                    20L, new BigDecimal("100.00"), 3L, FECHA, "x".repeat(251)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("250");
            verifyNoInteractions(asientoContableRepository);
            verify(ingresoRepository, never()).save(any());
        }

        @Test
        @DisplayName("acepta una glosa de exactamente 250 caracteres")
        void aceptaGlosaEnElLimite() {
            String glosa = "g".repeat(250);
            when(ingresoRepository.existsByPagoId(20L)).thenReturn(false);
            when(cuentaContableRepository.findById(3L)).thenReturn(Optional.of(caja()));
            when(cuentaContableRepository.findByCodigo(FinanzasServiceImpl.CODIGO_CUENTA_INGRESO_HOSPEDAJE))
                    .thenReturn(Optional.of(ingresoHospedaje()));
            simularGuardadoAsiento();
            when(ingresoRepository.save(any(Ingreso.class))).thenAnswer(inv -> inv.getArgument(0));

            finanzasService.registrarIngresoPorPago(20L, new BigDecimal("100.00"), 3L, FECHA, glosa);

            ArgumentCaptor<AsientoContable> captor = ArgumentCaptor.forClass(AsientoContable.class);
            verify(asientoContableRepository).save(captor.capture());
            assertThat(captor.getValue().getGlosa()).hasSize(250);
        }
    }

    @Nested
    @DisplayName("consultas")
    class Consultas {

        @Test
        @DisplayName("listarEgresos aplica el filtro de fechas y mapea a DTO paginado")
        void listarEgresos() {
            Egreso egreso = Egreso.builder()
                    .id(1L)
                    .concepto("Limpieza")
                    .monto(new BigDecimal("40.00"))
                    .fecha(FECHA)
                    .cuenta(gasto())
                    .asiento(AsientoContable.builder().id(50L).build())
                    .build();
            Page<Egreso> pagina = new PageImpl<>(List.of(egreso));
            when(egresoRepository.findAll(ArgumentMatchers.<Specification<Egreso>>any(), eq(PAGINA)))
                    .thenReturn(pagina);

            Page<EgresoResponse> resultado = finanzasService.listarEgresos(FECHA, FECHA.plusDays(5), PAGINA);

            assertThat(resultado.getTotalElements()).isEqualTo(1);
            assertThat(resultado.getContent().get(0).cuentaCodigo()).isEqualTo("5.1.01");
            assertThat(resultado.getContent().get(0).asientoId()).isEqualTo(50L);
        }

        @Test
        @DisplayName("listarIngresos sin filtros mapea a DTO paginado")
        void listarIngresos() {
            Ingreso ingreso = Ingreso.builder()
                    .id(7L)
                    .pagoId(20L)
                    .monto(new BigDecimal("100.00"))
                    .fecha(FECHA)
                    .cuenta(caja())
                    .asiento(AsientoContable.builder().id(50L).build())
                    .build();
            when(ingresoRepository.findAll(ArgumentMatchers.<Specification<Ingreso>>any(), eq(PAGINA)))
                    .thenReturn(new PageImpl<>(List.of(ingreso)));

            Page<IngresoResponse> resultado = finanzasService.listarIngresos(null, null, PAGINA);

            assertThat(resultado.getContent()).extracting(IngresoResponse::pagoId).containsExactly(20L);
        }

        @Test
        @DisplayName("listarIngresos aplica solo 'desde' y listarEgresos solo 'hasta' cuando el otro extremo es nulo")
        void listarConFiltrosParciales() {
            when(ingresoRepository.findAll(ArgumentMatchers.<Specification<Ingreso>>any(), eq(PAGINA)))
                    .thenReturn(Page.empty());
            when(egresoRepository.findAll(ArgumentMatchers.<Specification<Egreso>>any(), eq(PAGINA)))
                    .thenReturn(Page.empty());

            assertThat(finanzasService.listarIngresos(FECHA, null, PAGINA)).isEmpty();
            assertThat(finanzasService.listarEgresos(null, FECHA, PAGINA)).isEmpty();

            verify(ingresoRepository).findAll(ArgumentMatchers.<Specification<Ingreso>>any(), eq(PAGINA));
            verify(egresoRepository).findAll(ArgumentMatchers.<Specification<Egreso>>any(), eq(PAGINA));
        }

        @Test
        @DisplayName("acepta un rango de un solo día ('desde' igual a 'hasta')")
        void aceptaRangoDeUnDia() {
            when(egresoRepository.findAll(ArgumentMatchers.<Specification<Egreso>>any(), eq(PAGINA)))
                    .thenReturn(Page.empty());

            assertThat(finanzasService.listarEgresos(FECHA, FECHA, PAGINA)).isEmpty();
        }

        @Test
        @DisplayName("lanza BusinessException (422) si 'hasta' es anterior a 'desde'")
        void rechazaRangoInvalido() {
            assertThatThrownBy(() -> finanzasService.listarIngresos(FECHA, FECHA.minusDays(1), PAGINA))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("hasta");
            assertThatThrownBy(() -> finanzasService.listarEgresos(FECHA, FECHA.minusDays(1), PAGINA))
                    .isInstanceOf(BusinessException.class);
            verifyNoInteractions(ingresoRepository, egresoRepository);
        }
    }
}
