package ec.hotel.reservas.configuracion.controller;

import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.configuracion.dto.AsignarPermisosRequest;
import ec.hotel.reservas.configuracion.dto.PerfilRequest;
import ec.hotel.reservas.configuracion.dto.PerfilResponse;
import ec.hotel.reservas.configuracion.service.PerfilService;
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
@RequestMapping("/api/v1/perfiles")
@RequiredArgsConstructor
@Tag(name = "Perfiles y Permisos", description = "Gestión de perfiles de acceso y asignación de permisos RBAC")
public class PerfilController {

    private final PerfilService perfilService;

    @GetMapping
    @Operation(summary = "Listar perfiles", description = "Obtiene el listado paginado de perfiles y sus permisos asignados.")
    public ResponseEntity<ResponseRest<Page<PerfilResponse>>> listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("id").ascending());
        Page<PerfilResponse> resultado = perfilService.listar(pageable);
        return ResponseEntity.ok(ResponseRest.ok("Perfiles consultados correctamente", resultado));
    }

    @PostMapping
    @Operation(summary = "Registrar perfil")
    public ResponseEntity<ResponseRest<PerfilResponse>> crear(@Valid @RequestBody PerfilRequest request) {
        PerfilResponse creado = perfilService.crear(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResponseRest.created("Perfil registrado correctamente", creado));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar perfil por ID")
    public ResponseEntity<ResponseRest<PerfilResponse>> obtenerPorId(@PathVariable Long id) {
        PerfilResponse perfil = perfilService.obtenerPorId(id);
        return ResponseEntity.ok(ResponseRest.ok("Perfil consultado correctamente", perfil));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar nombre de perfil")
    public ResponseEntity<ResponseRest<PerfilResponse>> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody PerfilRequest request) {
        PerfilResponse actualizado = perfilService.actualizar(id, request);
        return ResponseEntity.ok(ResponseRest.ok("Perfil actualizado correctamente", actualizado));
    }

    @PutMapping("/{id}/permisos")
    @Operation(summary = "Asignar permisos a un perfil", description = "Reemplaza el conjunto de permisos asignados al perfil según los códigos enviados.")
    public ResponseEntity<ResponseRest<PerfilResponse>> asignarPermisos(
            @PathVariable Long id,
            @Valid @RequestBody AsignarPermisosRequest request) {
        PerfilResponse actualizado = perfilService.asignarPermisos(id, request);
        return ResponseEntity.ok(ResponseRest.ok("Permisos asignados correctamente", actualizado));
    }
}