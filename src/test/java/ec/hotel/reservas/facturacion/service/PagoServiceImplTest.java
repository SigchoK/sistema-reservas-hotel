package ec.hotel.reservas.facturacion.service;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.facturacion.dto.PagoRequest;
import ec.hotel.reservas.facturacion.dto.PagoResponse;
import ec.hotel.reservas.facturacion.dto.RegistroPagoResponse;
import ec.hotel.reservas.facturacion.model.DetalleFactura;
import ec.hotel.reservas.facturacion.model.EstadoFactura;
import ec.hotel.reservas.facturacion.model.Factura;
import ec.hotel.reservas.facturacion.model.MetodoPago;
import ec.hotel.reservas.facturacion.model.Pago;
import ec.hotel.reservas.facturacion.repository.FacturaRepository;
import ec.hotel.reservas.facturacion.repository.PagoRepository;
import ec.hotel.reservas.finanzas.dto.IngresoResponse;
import ec.hotel.reservas.finanzas.service.FinanzasService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PagoServiceImplTest {

    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-16T15:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate HOY = LocalDate.of(2026, 12, 16);

    @Mock
    private FacturaRepository facturaRepository;

    @Mock
    private PagoRepository pagoRepository;

    @Mock
    private FinanzasService finanzasService;

    private PagoServiceImpl pagoService;

    private PagoServiceImpl servicio() {
        if (pagoService == null) {
            pagoService = new PagoServiceImpl(facturaRepository, pagoRepository, finanzasService, RELOJ);
        }
        return pagoService;
    }

    /** Factura de 276.00 (3 noches × 80.00 + IVA 15%). */
    private static Factura factura() {
        Factura factura = Factura.builder().id(1L).numero("001-001-000000001").build();
        factura.agregarDetalle(DetalleFactura.builder()
                .descripcion("Hospedaje")
                .cantidad(new BigDecimal("3"))
                .precioUnitario(new BigDecimal("80.00"))
                .build());
        factura.calcularTotales(new BigDecimal("15"));
        return factura;
    }

    private void simularGuardadoPago() {
        when(pagoRepository.save(any(Pago.class))).thenAnswer(inv -> {
            Pago pago = inv.getArgument(0);
            pago.setId(20L);
            return pago;
        });
    }

    private static IngresoResponse ingreso(BigDecimal monto) {
        return new IngresoResponse(7L, 20L, monto, HOY, 3L, "1.1.01", "Caja", 50L);
    }

    @Nested
    @DisplayName("registrar")
    class Registrar {

        @Test
        @DisplayName("pago parcial: bloquea, guarda el pago, genera el ingreso y deja la factura en PAGO_PARCIAL")
        void registraPagoParcial() {
            Factura factura = factura();
            BigDecimal monto = new BigDecimal("100.00");
            when(facturaRepository.findConBloqueoById(1L)).thenReturn(Optional.of(factura));
            simularGuardadoPago();
            when(finanzasService.registrarIngresoPorPago(eq(20L), eq(monto), eq(3L), eq(HOY), anyString()))
                    .thenReturn(ingreso(monto));

            RegistroPagoResponse respuesta =
                    servicio().registrar(1L, new PagoRequest(monto, MetodoPago.TRANSFERENCIA, 3L));

            InOrder orden = inOrder(facturaRepository, pagoRepository, finanzasService);
            orden.verify(facturaRepository).findConBloqueoById(1L);
            orden.verify(pagoRepository).save(any(Pago.class));
            orden.verify(finanzasService).registrarIngresoPorPago(eq(20L), eq(monto), eq(3L), eq(HOY), anyString());
            orden.verify(facturaRepository).save(factura);

            assertThat(respuesta.pago().id()).isEqualTo(20L);
            assertThat(respuesta.pago().fechaHora()).isEqualTo(OffsetDateTime.now(RELOJ));
            assertThat(respuesta.ingresoId()).isEqualTo(7L);
            assertThat(respuesta.asientoId()).isEqualTo(50L);
            assertThat(respuesta.saldoPendiente()).isEqualByComparingTo("176.00");
            assertThat(respuesta.estadoFactura()).isEqualTo(EstadoFactura.PAGO_PARCIAL);
        }

        @Test
        @DisplayName("pago por el saldo completo deja la factura PAGADA")
        void registraPagoTotal() {
            Factura factura = factura();
            BigDecimal monto = new BigDecimal("276.00");
            when(facturaRepository.findConBloqueoById(1L)).thenReturn(Optional.of(factura));
            simularGuardadoPago();
            when(finanzasService.registrarIngresoPorPago(eq(20L), eq(monto), eq(3L), eq(HOY), anyString()))
                    .thenReturn(ingreso(monto));

            RegistroPagoResponse respuesta =
                    servicio().registrar(1L, new PagoRequest(monto, MetodoPago.EFECTIVO, 3L));

            assertThat(respuesta.saldoPendiente()).isEqualByComparingTo("0.00");
            assertThat(respuesta.estadoFactura()).isEqualTo(EstadoFactura.PAGADA);
        }

        @Test
        @DisplayName("lanza BusinessException (422) si el monto supera el saldo, sin guardar nada")
        void rechazaMontoMayorAlSaldo() {
            when(facturaRepository.findConBloqueoById(1L)).thenReturn(Optional.of(factura()));

            assertThatThrownBy(() -> servicio().registrar(1L,
                    new PagoRequest(new BigDecimal("300.00"), MetodoPago.EFECTIVO, 3L)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("saldo");
            verifyNoInteractions(pagoRepository, finanzasService);
        }

        @Test
        @DisplayName("propaga el error de finanzas (cuenta inválida) sin actualizar el estado de la factura")
        void propagaErrorDeFinanzas() {
            Factura factura = factura();
            BigDecimal monto = new BigDecimal("100.00");
            when(facturaRepository.findConBloqueoById(1L)).thenReturn(Optional.of(factura));
            simularGuardadoPago();
            when(finanzasService.registrarIngresoPorPago(eq(20L), eq(monto), eq(8L), eq(HOY), anyString()))
                    .thenThrow(new BusinessException("El ingreso debe registrarse en una cuenta de tipo ACTIVO"));

            assertThatThrownBy(() -> servicio().registrar(1L, new PagoRequest(monto, MetodoPago.EFECTIVO, 8L)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("ACTIVO");
            assertThat(factura.getEstado()).isEqualTo(EstadoFactura.EMITIDA);
            assertThat(factura.getPagos()).isEmpty();
            verify(facturaRepository, never()).save(any());
        }

        @Test
        @DisplayName("lanza ResourceNotFoundException (404) si la factura no existe")
        void rechazaFacturaInexistente() {
            when(facturaRepository.findConBloqueoById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio().registrar(99L,
                    new PagoRequest(new BigDecimal("10.00"), MetodoPago.EFECTIVO, 3L)))
                    .isInstanceOf(ResourceNotFoundException.class);
            verifyNoInteractions(pagoRepository, finanzasService);
        }
    }

    @Nested
    @DisplayName("listarPorFactura")
    class ListarPorFactura {

        @Test
        @DisplayName("devuelve los pagos de la factura")
        void listaPagos() {
            Factura factura = factura();
            Pago pago = Pago.builder().id(20L).factura(factura).monto(new BigDecimal("100.00"))
                    .metodo(MetodoPago.EFECTIVO).fechaHora(OffsetDateTime.now(RELOJ)).build();
            when(facturaRepository.existsById(1L)).thenReturn(true);
            when(pagoRepository.findByFacturaIdOrderByFechaHoraAscIdAsc(1L)).thenReturn(List.of(pago));

            List<PagoResponse> pagos = servicio().listarPorFactura(1L);

            assertThat(pagos).extracting(PagoResponse::id).containsExactly(20L);
            assertThat(pagos.get(0).facturaId()).isEqualTo(1L);
        }

        @Test
        @DisplayName("lanza ResourceNotFoundException (404) si la factura no existe")
        void rechazaFacturaInexistente() {
            when(facturaRepository.existsById(99L)).thenReturn(false);

            assertThatThrownBy(() -> servicio().listarPorFactura(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
            verifyNoInteractions(pagoRepository);
        }
    }
}
