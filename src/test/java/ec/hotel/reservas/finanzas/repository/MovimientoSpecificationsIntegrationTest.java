package ec.hotel.reservas.finanzas.repository;

import ec.hotel.reservas.configuracion.model.CuentaContable;
import ec.hotel.reservas.configuracion.model.TipoCuenta;
import ec.hotel.reservas.finanzas.model.AsientoContable;
import ec.hotel.reservas.finanzas.model.Egreso;
import ec.hotel.reservas.finanzas.model.Ingreso;
import ec.hotel.reservas.finanzas.model.LineaAsiento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Verifica contra H2 que los filtros de fecha compartidos funcionen sobre ingresos y egresos. */
@DataJpaTest
@ActiveProfiles("test")
class MovimientoSpecificationsIntegrationTest {

    private static final Sort POR_FECHA = Sort.by("fecha", "id");
    private static final LocalDate DIC_01 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DIC_15 = LocalDate.of(2026, 12, 15);
    private static final LocalDate DIC_31 = LocalDate.of(2026, 12, 31);

    @Autowired
    private TestEntityManager em;

    @Autowired
    private IngresoRepository ingresoRepository;

    @Autowired
    private EgresoRepository egresoRepository;

    private CuentaContable caja;
    private CuentaContable ingresoHospedaje;
    private CuentaContable gasto;
    private long pagoId;

    @BeforeEach
    void setUp() {
        caja = em.persist(cuenta("1.1.01", "Caja", TipoCuenta.ACTIVO));
        ingresoHospedaje = em.persist(cuenta("4.1.01", "Ingresos por hospedaje", TipoCuenta.INGRESO));
        gasto = em.persist(cuenta("5.1.01", "Gastos de mantenimiento", TipoCuenta.GASTO));

        ingreso(LocalDate.of(2026, 11, 30), "50.00");
        ingreso(DIC_01, "100.00");
        ingreso(DIC_15, "276.00");
        ingreso(DIC_31, "80.00");
        egreso(DIC_01, "Limpieza", "40.00");
        egreso(DIC_15, "Mantenimiento", "150.00");
        egreso(LocalDate.of(2027, 1, 2), "Lavandería", "25.00");
        em.flush();
        em.clear();
    }

    private static CuentaContable cuenta(String codigo, String nombre, TipoCuenta tipo) {
        return CuentaContable.builder().codigo(codigo).nombre(nombre).tipo(tipo).activa(true).build();
    }

    private AsientoContable asiento(LocalDate fecha, CuentaContable debe, CuentaContable haber, BigDecimal monto) {
        AsientoContable asiento = AsientoContable.builder().fecha(fecha).glosa("Movimiento " + fecha).build();
        asiento.agregarLinea(LineaAsiento.alDebe(debe, monto));
        asiento.agregarLinea(LineaAsiento.alHaber(haber, monto));
        return em.persist(asiento);
    }

    private void ingreso(LocalDate fecha, String monto) {
        BigDecimal valor = new BigDecimal(monto);
        em.persist(Ingreso.builder()
                .pagoId(++pagoId)
                .cuenta(caja)
                .asiento(asiento(fecha, caja, ingresoHospedaje, valor))
                .monto(valor)
                .fecha(fecha)
                .build());
    }

    private void egreso(LocalDate fecha, String concepto, String monto) {
        BigDecimal valor = new BigDecimal(monto);
        em.persist(Egreso.builder()
                .concepto(concepto)
                .cuenta(gasto)
                .asiento(asiento(fecha, gasto, caja, valor))
                .monto(valor)
                .fecha(fecha)
                .build());
    }

    @Test
    @DisplayName("conFechaDesde incluye la fecha límite inferior en ingresos")
    void ingresosDesdeInclusivo() {
        assertThat(ingresoRepository.findAll(MovimientoSpecifications.<Ingreso>conFechaDesde(DIC_15), POR_FECHA))
                .extracting(Ingreso::getFecha)
                .containsExactly(DIC_15, DIC_31);
    }

    @Test
    @DisplayName("conFechaHasta incluye la fecha límite superior en ingresos")
    void ingresosHastaInclusivo() {
        assertThat(ingresoRepository.findAll(MovimientoSpecifications.<Ingreso>conFechaHasta(DIC_01), POR_FECHA))
                .extracting(Ingreso::getMonto)
                .map(BigDecimal::toPlainString)
                .containsExactly("50.00", "100.00");
    }

    @Test
    @DisplayName("el rango combinado suma correctamente los ingresos del mes")
    void ingresosRangoCombinado() {
        Specification<Ingreso> diciembre = MovimientoSpecifications.<Ingreso>conFechaDesde(DIC_01)
                .and(MovimientoSpecifications.conFechaHasta(DIC_31));

        BigDecimal total = ingresoRepository.findAll(diciembre).stream()
                .map(Ingreso::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertThat(ingresoRepository.findAll(diciembre)).hasSize(3);
        assertThat(total).isEqualByComparingTo("456.00");
    }

    @Test
    @DisplayName("los mismos filtros genéricos funcionan sobre egresos")
    void egresosRango() {
        Specification<Egreso> diciembre = MovimientoSpecifications.<Egreso>conFechaDesde(DIC_01)
                .and(MovimientoSpecifications.conFechaHasta(DIC_31));

        assertThat(egresoRepository.findAll(diciembre, POR_FECHA))
                .extracting(Egreso::getConcepto)
                .containsExactly("Limpieza", "Mantenimiento");
        assertThat(egresoRepository.findAll(MovimientoSpecifications.<Egreso>conFechaDesde(DIC_31)))
                .extracting(Egreso::getConcepto)
                .containsExactly("Lavandería");
    }

    @Test
    @DisplayName("devuelve vacío si no hay movimientos en el rango")
    void rangoSinDatos() {
        Specification<Egreso> sinDatos = MovimientoSpecifications.<Egreso>conFechaDesde(LocalDate.of(2025, 1, 1))
                .and(MovimientoSpecifications.conFechaHasta(LocalDate.of(2025, 1, 31)));

        assertThat(egresoRepository.findAll(sinDatos)).isEmpty();
    }
}
