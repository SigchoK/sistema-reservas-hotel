package ec.hotel.reservas.facturacion.controller;

import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.facturacion.dto.FacturaDetalleResponse;
import ec.hotel.reservas.facturacion.dto.FacturaRequest;
import ec.hotel.reservas.facturacion.dto.FacturaResponse;
import ec.hotel.reservas.facturacion.dto.PagoRequest;
import ec.hotel.reservas.facturacion.dto.PagoResponse;
import ec.hotel.reservas.facturacion.dto.RegistroPagoResponse;
import ec.hotel.reservas.facturacion.model.EstadoFactura;
import ec.hotel.reservas.facturacion.service.FacturaService;
import ec.hotel.reservas.facturacion.service.PagoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/facturas")
@RequiredArgsConstructor
@Tag(name = "Facturación", description = "Emisión de facturas por reserva y registro transaccional de pagos")
public class FacturaController {

    private static final int TAMANIO_MAXIMO_PAGINA = 100;

    private final FacturaService facturaService;
    private final PagoService pagoService;

    @GetMapping
    @Operation(summary = "Listar facturas",
            description = "Devuelve las facturas paginadas con filtros opcionales por estado y rango de fecha de emisión.")
    public ResponseEntity<ResponseRest<Page<FacturaResponse>>> listar(
            @Parameter(description = "Filtro opcional por estado: EMITIDA, PAGO_PARCIAL o PAGADA")
            @RequestParam(required = false) EstadoFactura estado,
            @Parameter(description = "Fecha de emisión inicial inclusiva (YYYY-MM-DD)", example = "2026-12-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha de emisión final inclusiva (YYYY-MM-DD)", example = "2026-12-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @Parameter(description = "Número de página (base 0)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Cantidad de registros por página (máximo 100)")
            @RequestParam(defaultValue = "10") int size) {
        Page<FacturaResponse> resultado = facturaService.listar(estado, desde, hasta, construirPagina(page, size));
        return ResponseEntity.ok(ResponseRest.ok("Facturas consultadas correctamente", resultado));
    }

    @PostMapping
    @Operation(summary = "Emitir factura",
            description = "Emite la factura de una reserva: detalle por noches × tarifa pactada, impuesto según el "
                    + "parámetro IVA_PORCENTAJE y total. Una reserva solo puede tener una factura.")
    public ResponseEntity<ResponseRest<FacturaDetalleResponse>> emitir(@Valid @RequestBody FacturaRequest request) {
        FacturaDetalleResponse emitida = facturaService.emitir(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResponseRest.created("Factura emitida correctamente", emitida));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar factura por ID", description = "Incluye los detalles, el total pagado y el saldo pendiente.")
    public ResponseEntity<ResponseRest<FacturaDetalleResponse>> obtenerPorId(@PathVariable Long id) {
        FacturaDetalleResponse factura = facturaService.obtenerPorId(id);
        return ResponseEntity.ok(ResponseRest.ok("Factura consultada correctamente", factura));
    }

    @GetMapping("/{id}/pagos")
    @Operation(summary = "Consultar pagos de una factura")
    public ResponseEntity<ResponseRest<List<PagoResponse>>> listarPagos(@PathVariable Long id) {
        List<PagoResponse> pagos = pagoService.listarPorFactura(id);
        return ResponseEntity.ok(ResponseRest.ok("Pagos consultados correctamente", pagos));
    }

    @PostMapping("/{id}/pagos")
    @Operation(summary = "Registrar pago",
            description = "En una sola transacción: bloquea la factura, valida que el monto no supere el saldo, guarda el "
                    + "pago, genera el ingreso con su asiento contable (debe: cuentaId de ACTIVO, haber: Ingresos por "
                    + "Hospedaje) y actualiza la factura a PAGO_PARCIAL o PAGADA.")
    public ResponseEntity<ResponseRest<RegistroPagoResponse>> registrarPago(
            @PathVariable Long id,
            @Valid @RequestBody PagoRequest request) {
        RegistroPagoResponse registrado = pagoService.registrar(id, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResponseRest.created("Pago registrado correctamente", registrado));
    }

    private Pageable construirPagina(int page, int size) {
        int tamanioSeguro = Math.min(Math.max(size, 1), TAMANIO_MAXIMO_PAGINA);
        return PageRequest.of(Math.max(page, 0), tamanioSeguro,
                Sort.by(Sort.Order.desc("fechaEmision"), Sort.Order.desc("id")));
    }
}
