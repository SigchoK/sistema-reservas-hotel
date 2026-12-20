package ec.hotel.reservas.finanzas.controller;

import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.finanzas.dto.EgresoRequest;
import ec.hotel.reservas.finanzas.dto.EgresoResponse;
import ec.hotel.reservas.finanzas.dto.IngresoResponse;
import ec.hotel.reservas.finanzas.service.FinanzasService;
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

/**
 * Ingresos y egresos del establecimiento. No existe POST /ingresos:
 * todo ingreso se genera automáticamente al registrar un pago en facturación.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Finanzas", description = "Consulta de ingresos, registro de egresos y asientos contables asociados")
public class FinanzasController {

    private static final int TAMANIO_MAXIMO_PAGINA = 100;

    private final FinanzasService finanzasService;

    @GetMapping("/ingresos")
    @Operation(summary = "Listar ingresos",
            description = "Devuelve los ingresos generados por pagos, paginados y filtrables por rango de fechas.")
    public ResponseEntity<ResponseRest<Page<IngresoResponse>>> listarIngresos(
            @Parameter(description = "Fecha inicial inclusiva (YYYY-MM-DD)", example = "2026-12-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final inclusiva (YYYY-MM-DD)", example = "2026-12-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @Parameter(description = "Número de página (base 0)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Cantidad de registros por página (máximo 100)")
            @RequestParam(defaultValue = "10") int size) {
        Page<IngresoResponse> resultado = finanzasService.listarIngresos(desde, hasta, construirPagina(page, size));
        return ResponseEntity.ok(ResponseRest.ok("Ingresos consultados correctamente", resultado));
    }

    @GetMapping("/egresos")
    @Operation(summary = "Listar egresos",
            description = "Devuelve los egresos registrados, paginados y filtrables por rango de fechas.")
    public ResponseEntity<ResponseRest<Page<EgresoResponse>>> listarEgresos(
            @Parameter(description = "Fecha inicial inclusiva (YYYY-MM-DD)", example = "2026-12-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final inclusiva (YYYY-MM-DD)", example = "2026-12-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @Parameter(description = "Número de página (base 0)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Cantidad de registros por página (máximo 100)")
            @RequestParam(defaultValue = "10") int size) {
        Page<EgresoResponse> resultado = finanzasService.listarEgresos(desde, hasta, construirPagina(page, size));
        return ResponseEntity.ok(ResponseRest.ok("Egresos consultados correctamente", resultado));
    }

    @PostMapping("/egresos")
    @Operation(summary = "Registrar egreso",
            description = "Registra un gasto operativo en una cuenta de tipo GASTO activa y genera su asiento contable "
                    + "cuadrado (debe: cuenta de gasto, haber: Caja) en una sola transacción.")
    public ResponseEntity<ResponseRest<EgresoResponse>> registrarEgreso(@Valid @RequestBody EgresoRequest request) {
        EgresoResponse creado = finanzasService.registrarEgreso(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResponseRest.created("Egreso registrado correctamente", creado));
    }

    private Pageable construirPagina(int page, int size) {
        int tamanioSeguro = Math.min(Math.max(size, 1), TAMANIO_MAXIMO_PAGINA);
        return PageRequest.of(Math.max(page, 0), tamanioSeguro,
                Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id")));
    }
}
