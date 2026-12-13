package ec.hotel.reservas.configuracion.controller;

import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.configuracion.dto.CuentaContableRequest;
import ec.hotel.reservas.configuracion.dto.CuentaContableResponse;
import ec.hotel.reservas.configuracion.model.TipoCuenta;
import ec.hotel.reservas.configuracion.service.CuentaContableService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cuentas")
@RequiredArgsConstructor
@Tag(name = "Cuentas Contables", description = "Gestión del plan de cuentas jerárquico")
public class CuentaContableController {

    private final CuentaContableService cuentaContableService;

    @GetMapping
    @Operation(summary = "Listar cuentas contables", description = "Obtiene el listado paginado con filtros opcionales por tipo y estado activa.")
    public ResponseEntity<ResponseRest<Page<CuentaContableResponse>>> listar(
            @RequestParam(required = false) TipoCuenta tipo,
            @RequestParam(required = false) Boolean activa,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("codigo").ascending());
        Page<CuentaContableResponse> resultado = cuentaContableService.listar(tipo, activa, pageable);
        return ResponseEntity.ok(ResponseRest.ok("Cuentas contables consultadas correctamente", resultado));
    }

    @PostMapping
    @Operation(summary = "Registrar cuenta contable")
    public ResponseEntity<ResponseRest<CuentaContableResponse>> crear(@Valid @RequestBody CuentaContableRequest request) {
        CuentaContableResponse creada = cuentaContableService.crear(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResponseRest.created("Cuenta contable registrada correctamente", creada));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar cuenta contable por ID")
    public ResponseEntity<ResponseRest<CuentaContableResponse>> obtenerPorId(@PathVariable Long id) {
        CuentaContableResponse cuenta = cuentaContableService.obtenerPorId(id);
        return ResponseEntity.ok(ResponseRest.ok("Cuenta contable consultada correctamente", cuenta));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar cuenta contable")
    public ResponseEntity<ResponseRest<CuentaContableResponse>> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody CuentaContableRequest request) {
        CuentaContableResponse actualizada = cuentaContableService.actualizar(id, request);
        return ResponseEntity.ok(ResponseRest.ok("Cuenta contable actualizada correctamente", actualizada));
    }
}