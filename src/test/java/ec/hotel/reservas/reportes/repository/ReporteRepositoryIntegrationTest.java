package ec.hotel.reservas.reportes.repository;

import ec.hotel.reservas.clientes.model.Cliente;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Verifica contra H2 las consultas JPQL de libro diario, registro de huéspedes y ocupación. */
@DataJpaTest
@ActiveProfiles("test")
@Import(ReporteRepository.class)
class ReporteRepositoryIntegrationTest {

    private static final LocalDate DIC_01 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DIC_05 = LocalDate.of(2026, 12, 5);

    @Autowired
    private TestEntityManager em;

    @Autowired
    private ReporteRepository reporteRepository;

    private CuentaContable caja;
    private CuentaContable ingresoHospedaje;
    private Cliente cliente;
    private Habitacion hab101;
    private Habitacion hab102;
    private Habitacion hab103;

    @BeforeEach
    void setUp() {
        caja = em.persist(CuentaContable.builder()
                .codigo("1.1.01").nombre("Caja").tipo(TipoCuenta.ACTIVO).activa(true).build());
        ingresoHospedaje = em.persist(CuentaContable.builder()
                .codigo("4.1.01").nombre("Ingresos por hospedaje").tipo(TipoCuenta.INGRESO).activa(true).build());
        cliente = em.persist(Cliente.builder()
                .tipoDocumento("CEDULA").numeroDocumento("0911111111").nombres("Carlos").apellidos("Gómez").build());
        // Se persisten desordenadas para comprobar el ORDER BY por código.
        hab103 = em.persist(habitacion("103", EstadoHabitacion.OPERATIVA));
        hab101 = em.persist(habitacion("101", EstadoHabitacion.OPERATIVA));
        hab102 = em.persist(habitacion("102", EstadoHabitacion.FUERA_DE_SERVICIO));
    }

    private static Habitacion habitacion(String codigo, EstadoHabitacion estado) {
        return Habitacion.builder()
                .codigo(codigo).tipo("DOBLE").capacidad(2).tarifa(new BigDecimal("60.00")).estado(estado).build();
    }

    private Reserva reserva(Habitacion habitacion, LocalDate entrada, LocalDate salida, EstadoReserva estado) {
        return em.persist(Reserva.builder()
                .cliente(cliente)
                .habitacion(habitacion)
                .fechaEntrada(entrada)
                .fechaSalida(salida)
                .cantidadHuespedes(2)
                .tarifaPactada(new BigDecimal("60.00"))
                .estado(estado)
                .build());
    }

    private Huesped huesped(String documento, String nombres, String apellidos) {
        return em.persist(Huesped.builder()
                .tipoDocumento("CEDULA").numeroDocumento(documento).nombres(nombres).apellidos(apellidos).build());
    }

    private void asociar(Reserva reserva, Huesped huesped) {
        em.persist(new ReservaHuesped(reserva, huesped));
    }

    private AsientoContable asiento(LocalDate fecha, String glosa, String monto) {
        AsientoContable asiento = AsientoContable.builder().fecha(fecha).glosa(glosa).build();
        asiento.agregarLinea(LineaAsiento.alDebe(caja, new BigDecimal(monto)));
        asiento.agregarLinea(LineaAsiento.alHaber(ingresoHospedaje, new BigDecimal(monto)));
        return em.persist(asiento);
    }

    private void sincronizar() {
        em.flush();
        em.clear();
    }

    @Nested
    @DisplayName("buscarAsientosParaLibroDiario")
    class LibroDiario {

        private AsientoContable noviembre;
        private AsientoContable dic05Primero;
        private AsientoContable dic20;
        private AsientoContable dic05Segundo;

        @BeforeEach
        void datos() {
            noviembre = asiento(LocalDate.of(2026, 11, 30), "Pago noviembre", "80.00");
            dic05Primero = asiento(DIC_05, "Pago reserva #1", "120.00");
            dic20 = asiento(LocalDate.of(2026, 12, 20), "Pago reserva #2", "200.00");
            dic05Segundo = asiento(DIC_05, "Pago reserva #3", "45.50");
            sincronizar();
        }

        @Test
        @DisplayName("filtra por rango inclusivo, ordena por fecha e id y no duplica asientos por sus líneas")
        void filtraPorRangoYOrdena() {
            List<AsientoContable> resultado = reporteRepository.buscarAsientosParaLibroDiario(
                    DIC_05, LocalDate.of(2026, 12, 20));

            assertThat(resultado).extracting(AsientoContable::getId)
                    .containsExactly(dic05Primero.getId(), dic05Segundo.getId(), dic20.getId());
            assertThat(resultado).allSatisfy(a -> {
                assertThat(a.getLineas()).hasSize(2);
                assertThat(a.estaCuadrado()).isTrue();
            });
            assertThat(resultado.get(1).totalDebe()).isEqualByComparingTo("45.50");
            assertThat(resultado.get(1).getLineas())
                    .extracting(l -> l.getCuenta().getCodigo())
                    .containsExactlyInAnyOrder("1.1.01", "4.1.01");
        }

        @Test
        @DisplayName("sin filtros devuelve todos los asientos")
        void sinFiltros() {
            assertThat(reporteRepository.buscarAsientosParaLibroDiario(null, null))
                    .extracting(AsientoContable::getId)
                    .containsExactly(noviembre.getId(), dic05Primero.getId(), dic05Segundo.getId(), dic20.getId());
        }

        @Test
        @DisplayName("aplica solo 'desde' o solo 'hasta' cuando el otro extremo es nulo")
        void filtrosParciales() {
            assertThat(reporteRepository.buscarAsientosParaLibroDiario(DIC_01, null))
                    .extracting(AsientoContable::getId)
                    .containsExactly(dic05Primero.getId(), dic05Segundo.getId(), dic20.getId());
            assertThat(reporteRepository.buscarAsientosParaLibroDiario(null, LocalDate.of(2026, 11, 30)))
                    .extracting(AsientoContable::getId)
                    .containsExactly(noviembre.getId());
        }

        @Test
        @DisplayName("devuelve lista vacía si no hay asientos en el rango")
        void rangoSinDatos() {
            assertThat(reporteRepository.buscarAsientosParaLibroDiario(
                    LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31))).isEmpty();
        }
    }

    @Nested
    @DisplayName("buscarHuespedesConReserva")
    class RegistroHuespedes {

        private Reserva diciembre;
        private Reserva saleElDia01;
        private Reserva noviembre;

        @BeforeEach
        void datos() {
            diciembre = reserva(hab101, DIC_01, LocalDate.of(2026, 12, 4), EstadoReserva.CONFIRMADA);
            saleElDia01 = reserva(hab103, LocalDate.of(2026, 11, 28), DIC_01, EstadoReserva.FINALIZADA);
            noviembre = reserva(hab102, LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 25),
                    EstadoReserva.FINALIZADA);

            asociar(diciembre, huesped("0101", "Ana", "Torres"));
            asociar(diciembre, huesped("0102", "Luis", "Andrade"));
            asociar(saleElDia01, huesped("0103", "Pedro", "Mora"));
            asociar(noviembre, huesped("0104", "María", "Vera"));
            sincronizar();
        }

        @Test
        @DisplayName("incluye reservas que se cruzan con el rango y ordena por entrada desc y apellidos")
        void filtraYOrdena() {
            List<ReservaHuesped> resultado = reporteRepository.buscarHuespedesConReserva(DIC_01, DIC_05);

            assertThat(resultado)
                    .extracting(rh -> rh.getHuesped().getApellidos())
                    .containsExactly("Andrade", "Torres", "Mora");
            assertThat(resultado.get(0).getReserva().getHabitacion().getCodigo()).isEqualTo("101");
            assertThat(resultado.get(2).getReserva().getId()).isEqualTo(saleElDia01.getId());
        }

        @Test
        @DisplayName("sin filtros devuelve todos los huéspedes con reserva")
        void sinFiltros() {
            assertThat(reporteRepository.buscarHuespedesConReserva(null, null))
                    .extracting(rh -> rh.getReserva().getId())
                    .containsExactly(diciembre.getId(), diciembre.getId(), saleElDia01.getId(), noviembre.getId());
        }

        @Test
        @DisplayName("aplica solo 'hasta' sobre la fecha de entrada")
        void soloHasta() {
            assertThat(reporteRepository.buscarHuespedesConReserva(null, LocalDate.of(2026, 11, 27)))
                    .extracting(rh -> rh.getHuesped().getNombres())
                    .containsExactly("María");
        }

        @Test
        @DisplayName("devuelve lista vacía si ninguna reserva se cruza con el rango")
        void rangoSinDatos() {
            assertThat(reporteRepository.buscarHuespedesConReserva(
                    LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 10))).isEmpty();
        }
    }

    @Nested
    @DisplayName("ocupación")
    class Ocupacion {

        @Test
        @DisplayName("listarHabitaciones devuelve todas las habitaciones ordenadas por código")
        void listarHabitacionesOrdenadas() {
            sincronizar();

            assertThat(reporteRepository.listarHabitaciones())
                    .extracting(Habitacion::getCodigo)
                    .containsExactly("101", "102", "103");
        }

        @Test
        @DisplayName("buscarReservasParaOcupacion filtra por estado, cruce de fechas con salida exclusiva y ordena")
        void filtraReservasParaOcupacion() {
            Reserva r1 = reserva(hab101, DIC_01, LocalDate.of(2026, 12, 4), EstadoReserva.CONFIRMADA);
            Reserva r2 = reserva(hab101, LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 6),
                    EstadoReserva.FINALIZADA);
            Reserva entraElUltimoDia = reserva(hab103, DIC_05, LocalDate.of(2026, 12, 7), EstadoReserva.EN_CURSO);
            reserva(hab101, LocalDate.of(2026, 11, 28), DIC_01, EstadoReserva.FINALIZADA); // sale el día 'desde'
            reserva(hab102, LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 25), EstadoReserva.FINALIZADA);
            reserva(hab103, LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 4), EstadoReserva.PENDIENTE);
            reserva(hab103, LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 4), EstadoReserva.CANCELADA);
            sincronizar();

            List<Reserva> resultado = reporteRepository.buscarReservasParaOcupacion(DIC_01, DIC_05,
                    EnumSet.of(EstadoReserva.CONFIRMADA, EstadoReserva.EN_CURSO, EstadoReserva.FINALIZADA));

            assertThat(resultado).extracting(Reserva::getId)
                    .containsExactly(r1.getId(), r2.getId(), entraElUltimoDia.getId());
            assertThat(resultado).extracting(r -> r.getHabitacion().getCodigo())
                    .containsExactly("101", "101", "103");
        }

        @Test
        @DisplayName("buscarReservasParaOcupacion devuelve lista vacía si no hay reservas en el rango")
        void sinReservasEnRango() {
            reserva(hab101, DIC_01, LocalDate.of(2026, 12, 4), EstadoReserva.CONFIRMADA);
            sincronizar();

            assertThat(reporteRepository.buscarReservasParaOcupacion(
                    LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 5),
                    EnumSet.of(EstadoReserva.CONFIRMADA))).isEmpty();
        }
    }
}
