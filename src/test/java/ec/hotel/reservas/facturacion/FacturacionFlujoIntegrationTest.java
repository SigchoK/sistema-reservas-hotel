package ec.hotel.reservas.facturacion;

import ec.hotel.reservas.clientes.model.Cliente;
import ec.hotel.reservas.clientes.repository.ClienteRepository;
import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.configuracion.repository.CuentaContableRepository;
import ec.hotel.reservas.facturacion.dto.FacturaDetalleResponse;
import ec.hotel.reservas.facturacion.dto.FacturaRequest;
import ec.hotel.reservas.facturacion.dto.PagoRequest;
import ec.hotel.reservas.facturacion.dto.RegistroPagoResponse;
import ec.hotel.reservas.facturacion.model.EstadoFactura;
import ec.hotel.reservas.facturacion.model.MetodoPago;
import ec.hotel.reservas.facturacion.service.FacturaService;
import ec.hotel.reservas.facturacion.service.PagoService;
import ec.hotel.reservas.finanzas.model.AsientoContable;
import ec.hotel.reservas.finanzas.repository.AsientoContableRepository;
import ec.hotel.reservas.finanzas.service.FinanzasService;
import ec.hotel.reservas.habitaciones.dto.ReservaRequest;
import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import ec.hotel.reservas.habitaciones.model.Habitacion;
import ec.hotel.reservas.habitaciones.repository.HabitacionRepository;
import ec.hotel.reservas.habitaciones.service.ReservaService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Verifica contra H2 el flujo reserva → factura → pagos → ingresos y asientos contables. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class FacturacionFlujoIntegrationTest {

    @Autowired
    private ReservaService reservaService;
    @Autowired
    private FacturaService facturaService;
    @Autowired
    private PagoService pagoService;
    @Autowired
    private FinanzasService finanzasService;
    @Autowired
    private HabitacionRepository habitacionRepository;
    @Autowired
    private ClienteRepository clienteRepository;
    @Autowired
    private CuentaContableRepository cuentaContableRepository;
    @Autowired
    private AsientoContableRepository asientoContableRepository;
    @Autowired
    private EntityManager entityManager;

    private Long reservaId;
    private Long cuentaCajaId;

    @BeforeEach
    void setUp() {
        Long clienteId = clienteRepository.save(Cliente.builder().tipoDocumento("CEDULA").numeroDocumento("0988888888")
                .nombres("Carlos").apellidos("Gómez").build()).getId();
        Long habitacionId = habitacionRepository.save(Habitacion.builder().codigo("FT-101").tipo("Doble").capacidad(2)
                .tarifa(new BigDecimal("80.00")).estado(EstadoHabitacion.OPERATIVA).build()).getId();
        LocalDate entrada = LocalDate.now().plusDays(10);
        reservaId = reservaService.registrarConfirmada(
                new ReservaRequest(clienteId, habitacionId, entrada, entrada.plusDays(3), 2)).id();
        cuentaCajaId = cuentaContableRepository.findByCodigo("1.1.01").orElseThrow().getId();
    }

    @Test
    @DisplayName("emite la factura, registra pagos parcial y total con su ingreso y asiento cuadrado")
    void flujoCompletoDeFacturacionYPagos() {
        FacturaDetalleResponse factura = facturaService.emitir(new FacturaRequest(reservaId));

        assertThat(factura.total()).isEqualByComparingTo("276.00");
        assertThat(factura.estado()).isEqualTo(EstadoFactura.EMITIDA);
        assertThatThrownBy(() -> facturaService.emitir(new FacturaRequest(reservaId)))
                .isInstanceOf(ConflictException.class);

        RegistroPagoResponse parcial = pagoService.registrar(factura.id(),
                new PagoRequest(new BigDecimal("100.00"), MetodoPago.TRANSFERENCIA, cuentaCajaId));
        assertThat(parcial.estadoFactura()).isEqualTo(EstadoFactura.PAGO_PARCIAL);
        assertThat(parcial.saldoPendiente()).isEqualByComparingTo("176.00");

        RegistroPagoResponse total = pagoService.registrar(factura.id(),
                new PagoRequest(new BigDecimal("176.00"), MetodoPago.EFECTIVO, cuentaCajaId));
        assertThat(total.estadoFactura()).isEqualTo(EstadoFactura.PAGADA);

        assertThatThrownBy(() -> pagoService.registrar(factura.id(),
                new PagoRequest(new BigDecimal("1.00"), MetodoPago.EFECTIVO, cuentaCajaId)))
                .isInstanceOf(BusinessException.class);

        entityManager.flush();
        entityManager.clear();

        FacturaDetalleResponse consultada = facturaService.obtenerPorId(factura.id());
        assertThat(consultada.totalPagado()).isEqualByComparingTo("276.00");
        assertThat(consultada.saldoPendiente()).isEqualByComparingTo("0.00");
        assertThat(consultada.estado()).isEqualTo(EstadoFactura.PAGADA);
        assertThat(pagoService.listarPorFactura(factura.id())).hasSize(2);

        assertThat(finanzasService.listarIngresos(null, null, PageRequest.of(0, 10)).getContent())
                .extracting(i -> i.pagoId())
                .containsExactlyInAnyOrder(parcial.pago().id(), total.pago().id());

        AsientoContable asiento = asientoContableRepository.findById(parcial.asientoId()).orElseThrow();
        assertThat(asiento.estaCuadrado()).isTrue();
        assertThat(asiento.totalDebe()).isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("no permite facturar una reserva cancelada")
    void rechazaReservaCancelada() {
        reservaService.cancelar(reservaId);

        assertThatThrownBy(() -> facturaService.emitir(new FacturaRequest(reservaId)))
                .isInstanceOf(BusinessException.class);
    }
}
