package ec.hotel.reservas.habitaciones.controller;

import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.habitaciones.dto.HabitacionRequest;
import ec.hotel.reservas.habitaciones.dto.HabitacionResponse;
import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import ec.hotel.reservas.habitaciones.service.HabitacionService;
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

@RestController
@RequestMapping("/api/v1/habitaciones")
@RequiredArgsConstructor
@Tag(name = "Habitaciones", description = "Catálogo de habitaciones y consulta de disponibilidad")
public class HabitacionController {

    private static final int TAMANIO_MAXIMO_PAGINA = 100;

    private final HabitacionService habitacionService;

    @GetMapping
    @Operation(summary = "Listar habitaciones", description = "Devuelve el catálogo paginado con filtros opcionales por estado y tipo.")
    public ResponseEntity<ResponseRest<Page<HabitacionResponse>>> listar(
            @Parameter(description = "Número de página (base 0)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Cantidad de registros por página (máximo 100)")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Filtro opcional por estado: OPERATIVA o FUERA_DE_SERVICIO")
            @RequestParam(required = false) EstadoHabitacion estado,
            @Parameter(description = "Filtro opcional por tipo de habitación (sin distinguir mayúsculas)")
            @RequestParam(required = false) String tipo) {
        Page<HabitacionResponse> resultado = habitacionService.listar(estado, tipo, construirPagina(page, size));
        return ResponseEntity.ok(ResponseRest.ok("Habitaciones consultadas correctamente", resultado));
    }

    @GetMapping("/disponibilidad")
    @Operation(summary = "Consultar disponibilidad",
            description = "Devuelve las habitaciones OPERATIVAS sin reservas CONFIRMADA o EN_CURSO que se crucen con el período. "
                    + "La fecha de salida debe ser posterior a la de entrada.")
    public ResponseEntity<ResponseRest<Page<HabitacionResponse>>> consultarDisponibilidad(
            @Parameter(description = "Fecha de entrada (YYYY-MM-DD)", example = "2026-12-20")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate entrada,
            @Parameter(description = "Fecha de salida (YYYY-MM-DD)", example = "2026-12-23")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate salida,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Page<HabitacionResponse> resultado =
                habitacionService.consultarDisponibilidad(entrada, salida, construirPagina(page, size));
        return ResponseEntity.ok(ResponseRest.ok("Disponibilidad consultada correctamente", resultado));
    }

    @PostMapping
    @Operation(summary = "Registrar habitación", description = "Crea una habitación validando código único, capacidad y tarifa mayores a 0.")
    public ResponseEntity<ResponseRest<HabitacionResponse>> crear(@Valid @RequestBody HabitacionRequest request) {
        HabitacionResponse creada = habitacionService.crear(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResponseRest.created("Habitación registrada correctamente", creada));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar habitación por ID")
    public ResponseEntity<ResponseRest<HabitacionResponse>> obtenerPorId(@PathVariable Long id) {
        HabitacionResponse habitacion = habitacionService.obtenerPorId(id);
        return ResponseEntity.ok(ResponseRest.ok("Habitación consultada correctamente", habitacion));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar habitación", description = "Actualiza los datos de la habitación; si no se envía estado, se conserva el actual.")
    public ResponseEntity<ResponseRest<HabitacionResponse>> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody HabitacionRequest request) {
        HabitacionResponse actualizada = habitacionService.actualizar(id, request);
        return ResponseEntity.ok(ResponseRest.ok("Habitación actualizada correctamente", actualizada));
    }

    private Pageable construirPagina(int page, int size) {
        int tamanioSeguro = Math.min(Math.max(size, 1), TAMANIO_MAXIMO_PAGINA);
        return PageRequest.of(Math.max(page, 0), tamanioSeguro, Sort.by("id").ascending());
    }
}
