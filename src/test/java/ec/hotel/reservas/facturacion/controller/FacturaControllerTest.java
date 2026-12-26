package ec.hotel.reservas.facturacion.controller;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.facturacion.dto.DetalleFacturaResponse;
import ec.hotel.reservas.facturacion.dto.FacturaDetalleResponse;
import ec.hotel.reservas.facturacion.dto.FacturaRequest;
import ec.hotel.reservas.facturacion.dto.FacturaResponse;
import ec.hotel.reservas.facturacion.dto.PagoRequest;
import ec.hotel.reservas.facturacion.dto.PagoResponse;
import ec.hotel.reservas.facturacion.dto.RegistroPagoResponse;
import ec.hotel.reservas.facturacion.model.EstadoFactura;
import ec.hotel.reservas.facturacion.model.MetodoPago;
import ec.hotel.reservas.facturacion.service.FacturaService;
import ec.hotel.reservas.facturacion.service.PagoService;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacturaControllerTest {

    private static final LocalDate EMISION = LocalDate.of(2026, 12, 16);
    private static final Sort ORDEN_ESPERADO = Sort.by(Sort.Order.desc("fechaEmision"), Sort.Order.desc("id"));

    @Mock
    private FacturaService facturaService;

    @Mock
    private PagoService pagoService;

    @InjectMocks
    private FacturaController facturaController;

    private static FacturaResponse facturaEjemplo() {
        return new FacturaResponse(1L, "001-001-000000001", 25L, EMISION,
                new BigDecimal("240.00"), new BigDecimal("36.00"), new BigDecimal("276.00"), EstadoFactura.EMITIDA);
    }

    private static FacturaDetalleResponse detalleEjemplo(BigDecimal pagado, EstadoFactura estado) {
        BigDecimal total = new BigDecimal("276.00");
        return new FacturaDetalleResponse(1L, "001-001-000000001", 25L, 15L, "Carlos Gómez", EMISION,
                List.of(new DetalleFacturaResponse(1L, "Hospedaje habitación H-101 - 3 noches",
                        new BigDecimal("3"), new BigDecimal("80.00"), new BigDecimal("240.00"))),
                new BigDecimal("240.00"), new BigDecimal("36.00"), total, pagado, total.subtract(pagado), estado);
    }

    private static PagoResponse pagoEjemplo(String monto) {
        return new PagoResponse(3L, 1L, new BigDecimal(monto), MetodoPago.EFECTIVO,
                OffsetDateTime.of(2026, 12, 16, 10, 0, 0, 0, ZoneOffset.ofHours(-5)));
    }

    @Test
    @DisplayName("listar ordena por fecha de emisión e id descendentes, acota paginación y delega filtros")
    void listarFacturas() {
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 31);
        FacturaResponse dto = facturaEjemplo();
        when(facturaService.listar(eq(EstadoFactura.EMITIDA), eq(desde), eq(hasta), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(dto)));

        ResponseEntity<ResponseRest<Page<FacturaResponse>>> resp =
                facturaController.listar(EstadoFactura.EMITIDA, desde, hasta, -3, 500);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(facturaService).listar(eq(EstadoFactura.EMITIDA), eq(desde), eq(hasta), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(100);
        assertThat(captor.getValue().getSort()).isEqualTo(ORDEN_ESPERADO);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getMessage()).isEqualTo("Facturas consultadas correctamente");
        assertThat(resp.getBody().getData().getContent()).containsExactly(dto);
    }

    @Test
    @DisplayName("listar usa tamaño mínimo 1 cuando se envía un tamaño no positivo y respeta la página solicitada")
    void listarAcotaTamanioMinimo() {
        when(facturaService.listar(isNull(), isNull(), isNull(), any(Pageable.class))).thenReturn(Page.empty());

        facturaController.listar(null, null, null, 2, 0);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(facturaService).listar(isNull(), isNull(), isNull(), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(2);
        assertThat(captor.getValue().getPageSize()).isEqualTo(1);
    }

    @Test
    @DisplayName("emitir responde 201 con subtotal, IVA y total de la factura")
    void emitirFactura() {
        FacturaRequest request = new FacturaRequest(25L);
        FacturaDetalleResponse emitida = detalleEjemplo(BigDecimal.ZERO, EstadoFactura.EMITIDA);
        when(facturaService.emitir(request)).thenReturn(emitida);

        ResponseEntity<ResponseRest<FacturaDetalleResponse>> resp = facturaController.emitir(request);

        verify(facturaService).emitir(request);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody().getStatus()).isEqualTo(201);
        assertThat(resp.getBody().getMessage()).isEqualTo("Factura emitida correctamente");
        FacturaDetalleResponse data = resp.getBody().getData();
        assertThat(data.subtotal().add(data.impuesto())).isEqualByComparingTo(data.total());
        assertThat(data.saldoPendiente()).isEqualByComparingTo("276.00");
        verifyNoInteractions(pagoService);
    }

    @Test
    @DisplayName("obtenerPorId responde 200 con detalle, total pagado y saldo pendiente")
    void obtenerFacturaPorId() {
        FacturaDetalleResponse factura = detalleEjemplo(new BigDecimal("100.00"), EstadoFactura.PAGO_PARCIAL);
        when(facturaService.obtenerPorId(1L)).thenReturn(factura);

        ResponseEntity<ResponseRest<FacturaDetalleResponse>> resp = facturaController.obtenerPorId(1L);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getMessage()).isEqualTo("Factura consultada correctamente");
        assertThat(resp.getBody().getData().totalPagado()).isEqualByComparingTo("100.00");
        assertThat(resp.getBody().getData().saldoPendiente()).isEqualByComparingTo("176.00");
        assertThat(resp.getBody().getData().estado()).isEqualTo(EstadoFactura.PAGO_PARCIAL);
    }

    @Test
    @DisplayName("obtenerPorId propaga ResourceNotFoundException si la factura no existe")
    void obtenerFacturaInexistente() {
        when(facturaService.obtenerPorId(99L))
                .thenThrow(new ResourceNotFoundException("Factura no encontrada con id: 99"));

        assertThatThrownBy(() -> facturaController.obtenerPorId(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("listarPagos responde 200 con los pagos de la factura")
    void listarPagosDeFactura() {
        List<PagoResponse> pagos = List.of(pagoEjemplo("100.00"), pagoEjemplo("76.00"));
        when(pagoService.listarPorFactura(1L)).thenReturn(pagos);

        ResponseEntity<ResponseRest<List<PagoResponse>>> resp = facturaController.listarPagos(1L);

        verify(pagoService).listarPorFactura(1L);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getMessage()).isEqualTo("Pagos consultados correctamente");
        assertThat(resp.getBody().getData()).extracting(PagoResponse::monto)
                .map(BigDecimal::toPlainString)
                .containsExactly("100.00", "76.00");
        verifyNoInteractions(facturaService);
    }

    @Test
    @DisplayName("registrarPago responde 201 con el ingreso, asiento y nuevo estado de la factura")
    void registrarPago() {
        PagoRequest request = new PagoRequest(new BigDecimal("276.00"), MetodoPago.EFECTIVO, 3L);
        RegistroPagoResponse registrado = new RegistroPagoResponse(
                pagoEjemplo("276.00"), 7L, 50L, BigDecimal.ZERO.setScale(2), EstadoFactura.PAGADA);
        when(pagoService.registrar(1L, request)).thenReturn(registrado);

        ResponseEntity<ResponseRest<RegistroPagoResponse>> resp = facturaController.registrarPago(1L, request);

        verify(pagoService).registrar(1L, request);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody().getStatus()).isEqualTo(201);
        assertThat(resp.getBody().getMessage()).isEqualTo("Pago registrado correctamente");
        RegistroPagoResponse data = resp.getBody().getData();
        assertThat(data.ingresoId()).isEqualTo(7L);
        assertThat(data.asientoId()).isEqualTo(50L);
        assertThat(data.saldoPendiente()).isEqualByComparingTo("0.00");
        assertThat(data.estadoFactura()).isEqualTo(EstadoFactura.PAGADA);
    }

    @Test
    @DisplayName("registrarPago propaga la BusinessException si el monto supera el saldo")
    void registrarPagoQueSuperaSaldo() {
        PagoRequest request = new PagoRequest(new BigDecimal("999.00"), MetodoPago.TARJETA_CREDITO, 3L);
        when(pagoService.registrar(1L, request))
                .thenThrow(new BusinessException("El monto del pago (999.00) supera el saldo pendiente"));

        assertThatThrownBy(() -> facturaController.registrarPago(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("saldo");
    }
}
