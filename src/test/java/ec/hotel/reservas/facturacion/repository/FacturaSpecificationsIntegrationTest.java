package ec.hotel.reservas.facturacion.repository;

import ec.hotel.reservas.clientes.model.Cliente;
import ec.hotel.reservas.facturacion.model.EstadoFactura;
import ec.hotel.reservas.facturacion.model.Factura;
import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.model.Habitacion;
import ec.hotel.reservas.habitaciones.model.Reserva;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Verifica contra H2 que los filtros dinámicos de facturas se traduzcan a los predicados esperados. */
@DataJpaTest
@ActiveProfiles("test")
class FacturaSpecificationsIntegrationTest {

    private static final Sort POR_FECHA = Sort.by("fechaEmision", "id");

    @Autowired
    private TestEntityManager em;

    @Autowired
    private FacturaRepository facturaRepository;

    private Cliente cliente;
    private Habitacion habitacion;
    private int secuencia;

    @BeforeEach
    void setUp() {
        cliente = em.persist(Cliente.builder()
                .tipoDocumento("CEDULA").numeroDocumento("0922222222").nombres("Carlos").apellidos("Gómez").build());
        habitacion = em.persist(Habitacion.builder()
                .codigo("201").tipo("DOBLE").capacidad(2).tarifa(new BigDecimal("80.00"))
                .estado(EstadoHabitacion.OPERATIVA).build());

        factura(LocalDate.of(2026, 11, 30), EstadoFactura.EMITIDA);
        factura(LocalDate.of(2026, 12, 1), EstadoFactura.EMITIDA);
        factura(LocalDate.of(2026, 12, 15), EstadoFactura.PAGADA);
        factura(LocalDate.of(2026, 12, 31), EstadoFactura.PAGO_PARCIAL);
        em.flush();
        em.clear();
    }

    /** Cada factura necesita su propia reserva por la restricción única reserva_id. */
    private void factura(LocalDate emision, EstadoFactura estado) {
        secuencia++;
        Reserva reserva = em.persist(Reserva.builder()
                .cliente(cliente)
                .habitacion(habitacion)
                .fechaEntrada(emision.minusDays(3))
                .fechaSalida(emision)
                .cantidadHuespedes(1)
                .tarifaPactada(new BigDecimal("80.00"))
                .estado(EstadoReserva.FINALIZADA)
                .build());
        em.persist(Factura.builder()
                .reserva(reserva)
                .numero(String.format("001-001-%09d", secuencia))
                .fechaEmision(emision)
                .subtotal(new BigDecimal("240.00"))
                .impuesto(new BigDecimal("36.00"))
                .total(new BigDecimal("276.00"))
                .estado(estado)
                .build());
    }

    @Test
    @DisplayName("conEstado devuelve solo las facturas del estado indicado")
    void filtraPorEstado() {
        assertThat(facturaRepository.findAll(FacturaSpecifications.conEstado(EstadoFactura.EMITIDA), POR_FECHA))
                .extracting(Factura::getFechaEmision)
                .containsExactly(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 1));
        assertThat(facturaRepository.findAll(FacturaSpecifications.conEstado(EstadoFactura.PAGADA)))
                .extracting(Factura::getNumero)
                .containsExactly("001-001-000000003");
    }

    @Test
    @DisplayName("emitidaDesde incluye la fecha límite inferior")
    void filtraDesdeInclusivo() {
        assertThat(facturaRepository.findAll(FacturaSpecifications.emitidaDesde(LocalDate.of(2026, 12, 15)), POR_FECHA))
                .extracting(Factura::getEstado)
                .containsExactly(EstadoFactura.PAGADA, EstadoFactura.PAGO_PARCIAL);
    }

    @Test
    @DisplayName("emitidaHasta incluye la fecha límite superior")
    void filtraHastaInclusivo() {
        assertThat(facturaRepository.findAll(FacturaSpecifications.emitidaHasta(LocalDate.of(2026, 12, 1)), POR_FECHA))
                .extracting(Factura::getFechaEmision)
                .containsExactly(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 1));
    }

    @Test
    @DisplayName("los filtros se combinan con AND")
    void combinaFiltros() {
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 31);

        assertThat(facturaRepository.findAll(
                FacturaSpecifications.conEstado(EstadoFactura.EMITIDA)
                        .and(FacturaSpecifications.emitidaDesde(desde))
                        .and(FacturaSpecifications.emitidaHasta(hasta))))
                .extracting(Factura::getFechaEmision)
                .containsExactly(desde);
        assertThat(facturaRepository.findAll(
                FacturaSpecifications.emitidaDesde(desde).and(FacturaSpecifications.emitidaHasta(hasta))))
                .hasSize(3);
    }

    @Test
    @DisplayName("devuelve vacío si ninguna factura cumple el rango")
    void rangoSinDatos() {
        assertThat(facturaRepository.findAll(
                FacturaSpecifications.emitidaDesde(LocalDate.of(2027, 1, 1))
                        .and(FacturaSpecifications.emitidaHasta(LocalDate.of(2027, 1, 31))))).isEmpty();
    }
}
