package ec.hotel.reservas.configuracion.controller;

import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.configuracion.dto.UsuarioCreateRequest;
import ec.hotel.reservas.configuracion.dto.UsuarioResponse;
import ec.hotel.reservas.configuracion.dto.UsuarioUpdateRequest;
import ec.hotel.reservas.configuracion.service.UsuarioService;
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
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuarios", description = "Gestión de cuentas de usuarios del sistema")
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    @Operation(summary = "Listar usuarios", description = "Obtiene el listado paginado de usuarios sin exponer contraseñas.")
    public ResponseEntity<ResponseRest<Page<UsuarioResponse>>> listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("id").ascending());
        Page<UsuarioResponse> resultado = usuarioService.listar(pageable);
        return ResponseEntity.ok(ResponseRest.ok("Usuarios consultados correctamente", resultado));
    }

    @PostMapping
    @Operation(summary = "Registrar usuario", description = "Crea un nuevo usuario cifrando su contraseña con BCrypt.")
    public ResponseEntity<ResponseRest<UsuarioResponse>> crear(@Valid @RequestBody UsuarioCreateRequest request) {
        UsuarioResponse creado = usuarioService.crear(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResponseRest.created("Usuario registrado correctamente", creado));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar usuario por ID")
    public ResponseEntity<ResponseRest<UsuarioResponse>> obtenerPorId(@PathVariable Long id) {
        UsuarioResponse usuario = usuarioService.obtenerPorId(id);
        return ResponseEntity.ok(ResponseRest.ok("Usuario consultado correctamente", usuario));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar usuario", description = "Actualiza los datos del usuario; si se envía contraseña nueva, se cifra con BCrypt.")
    public ResponseEntity<ResponseRest<UsuarioResponse>> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioUpdateRequest request) {
        UsuarioResponse actualizado = usuarioService.actualizar(id, request);
        return ResponseEntity.ok(ResponseRest.ok("Usuario actualizado correctamente", actualizado));
    }

    @PatchMapping("/{id}/desactivacion")
    @Operation(summary = "Desactivar cuenta de usuario", description = "Marca el usuario con activo = false para revocar su acceso.")
    public ResponseEntity<ResponseRest<UsuarioResponse>> desactivar(@PathVariable Long id) {
        UsuarioResponse desactivado = usuarioService.desactivar(id);
        return ResponseEntity.ok(ResponseRest.ok("Usuario desactivado correctamente", desactivado));
    }
}