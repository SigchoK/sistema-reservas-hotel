package ec.hotel.reservas.configuracion.controller;

import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.configuracion.dto.ParametroResponse;
import ec.hotel.reservas.configuracion.dto.ParametroUpdateRequest;
import ec.hotel.reservas.configuracion.service.ParametroSistemaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/parametros")
@RequiredArgsConstructor
@Tag(name = "Parámetros del Sistema", description = "Consulta y actualización de parámetros generales del hotel")
public class ParametroSistemaController {

    private final ParametroSistemaService parametroSistemaService;

    @GetMapping
    @Operation(summary = "Listar parámetros del sistema")
    public ResponseEntity<ResponseRest<List<ParametroResponse>>> listar() {
        List<ParametroResponse> parametros = parametroSistemaService.listar();
        return ResponseEntity.ok(ResponseRest.ok("Parámetros consultados correctamente", parametros));
    }

    @GetMapping("/{clave}")
    @Operation(summary = "Consultar parámetro por clave")
    public ResponseEntity<ResponseRest<ParametroResponse>> obtenerPorClave(@PathVariable String clave) {
        ParametroResponse parametro = parametroSistemaService.obtenerPorClave(clave);
        return ResponseEntity.ok(ResponseRest.ok("Parámetro consultado correctamente", parametro));
    }

    @PutMapping("/{clave}")
    @Operation(summary = "Actualizar valor de un parámetro")
    public ResponseEntity<ResponseRest<ParametroResponse>> actualizar(
            @PathVariable String clave,
            @Valid @RequestBody ParametroUpdateRequest request) {
        ParametroResponse actualizado = parametroSistemaService.actualizar(clave, request);
        return ResponseEntity.ok(ResponseRest.ok("Parámetro actualizado correctamente", actualizado));
    }
}