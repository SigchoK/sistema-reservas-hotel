package ec.hotel.reservas.habitaciones.controller;

import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.habitaciones.dto.HistorialReservaResponse;
import ec.hotel.reservas.habitaciones.dto.ReservaDetalleResponse;
import ec.hotel.reservas.habitaciones.dto.ReservaHuespedesRequest;
import ec.hotel.reservas.habitaciones.dto.ReservaRequest;
import ec.hotel.reservas.habitaciones.dto.ReservaResponse;
import ec.hotel.reservas.habitaciones.dto.ReservaUpdateRequest;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.service.ReservaService;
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
@RequestMapping("/api/v1/reservas")
@RequiredArgsConstructor
@Tag(name = "Reservas", description = "Registro, ciclo de vida, huéspedes e historial de reservas")
public class ReservaController {

    private static final int TAMANIO_MAXIMO_PAGINA = 100;

    private final ReservaService reservaService;

    @GetMapping
    @Operation(summary = "Listar reservas",
            description = "Listado paginado con filtros opcionales por estado, cliente y rango de fechas (reservas que se cruzan con el rango).")
    public ResponseEntity<ResponseRest<Page<ReservaResponse>>> listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Filtro opcional por estado de la reserva")
            @RequestParam(required = false) EstadoReserva estado,
            @Parameter(description = "Filtro opcional por ID de cliente")
            @RequestParam(required = false) Long clienteId,
            @Parameter(description = "Fecha inicial del rango (YYYY-MM-DD)", example = "2026-12-20")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final del rango (YYYY-MM-DD)", example = "2026-12-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        Page<ReservaResponse> resultado =
                reservaService.listar(estado, clienteId, desde, hasta, construirPagina(page, size, "id"));
        return ResponseEntity.ok(ResponseRest.ok("Reservas consultadas correctamente", resultado));
    }

    @PostMapping
    @Operation(summary = "Registrar y confirmar reserva",
            description = "Registra la reserva en estado CONFIRMADA si la habitación está disponible. La tarifa pactada la asigna el sistema.")
    public ResponseEntity<ResponseRest<ReservaResponse>> registrarConfirmada(@Valid @RequestBody ReservaRequest request) {
        ReservaResponse creada = reservaService.registrarConfirmada(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResponseRest.created("Reserva registrada y confirmada correctamente", creada));
    }

    @PostMapping("/pendientes")
    @Operation(summary = "Registrar reserva pendiente",
            description = "Registra la reserva en estado PENDIENTE; la disponibilidad se verifica al confirmarla.")
    public ResponseEntity<ResponseRest<ReservaResponse>> registrarPendiente(@Valid @RequestBody ReservaRequest request) {
        ReservaResponse creada = reservaService.registrarPendiente(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResponseRest.created("Reserva registrada en estado pendiente", creada));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar reserva por ID", description = "Incluye los huéspedes asociados.")
    public ResponseEntity<ResponseRest<ReservaDetalleResponse>> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(ResponseRest.ok("Reserva consultada correctamente", reservaService.obtenerPorId(id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar reserva",
            description = "Modifica habitación, fechas y cantidad de huéspedes de una reserva PENDIENTE o CONFIRMADA. "
                    + "Si está CONFIRMADA se verifica que no haya cruce de fechas.")
    public ResponseEntity<ResponseRest<ReservaResponse>> actualizar(@PathVariable Long id,
                                                                    @Valid @RequestBody ReservaUpdateRequest request) {
        return ResponseEntity.ok(ResponseRest.ok("Reserva actualizada correctamente", reservaService.actualizar(id, request)));
    }

    @PostMapping("/{id}/confirmacion")
    @Operation(summary = "Confirmar reserva", description = "PENDIENTE → CONFIRMADA, verificando que no haya cruce de fechas.")
    public ResponseEntity<ResponseRest<ReservaResponse>> confirmar(@PathVariable Long id) {
        return ResponseEntity.ok(ResponseRest.ok("Reserva confirmada correctamente", reservaService.confirmar(id)));
    }

    @PostMapping("/{id}/cancelacion")
    @Operation(summary = "Cancelar reserva", description = "PENDIENTE o CONFIRMADA → CANCELADA.")
    public ResponseEntity<ResponseRest<ReservaResponse>> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(ResponseRest.ok("Reserva cancelada correctamente", reservaService.cancelar(id)));
    }

    @PutMapping("/{id}/huespedes")
    @Operation(summary = "Asociar huéspedes",
            description = "Reemplaza la lista de huéspedes de la reserva; registra los huéspedes nuevos por su documento.")
    public ResponseEntity<ResponseRest<ReservaDetalleResponse>> actualizarHuespedes(
            @PathVariable Long id,
            @Valid @RequestBody ReservaHuespedesRequest request) {
        return ResponseEntity.ok(ResponseRest.ok("Huéspedes de la reserva actualizados correctamente",
                reservaService.actualizarHuespedes(id, request)));
    }

    @PostMapping("/{id}/entrada")
    @Operation(summary = "Registrar entrada",
            description = "CONFIRMADA → EN_CURSO. Exige huéspedes asociados y fecha actual dentro de la estancia; anota el ingreso real.")
    public ResponseEntity<ResponseRest<ReservaDetalleResponse>> registrarEntrada(@PathVariable Long id) {
        return ResponseEntity.ok(ResponseRest.ok("Entrada registrada correctamente", reservaService.registrarEntrada(id)));
    }

    @PostMapping("/{id}/salida")
    @Operation(summary = "Registrar salida", description = "EN_CURSO → FINALIZADA; anota la salida real.")
    public ResponseEntity<ResponseRest<ReservaDetalleResponse>> registrarSalida(@PathVariable Long id) {
        return ResponseEntity.ok(ResponseRest.ok("Salida registrada correctamente", reservaService.registrarSalida(id)));
    }

    @GetMapping("/{id}/historial")
    @Operation(summary = "Consultar historial de la reserva", description = "Acciones registradas, de la más antigua a la más reciente.")
    public ResponseEntity<ResponseRest<Page<HistorialReservaResponse>>> consultarHistorial(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<HistorialReservaResponse> resultado =
                reservaService.consultarHistorial(id, construirPagina(page, size, "fechaHora", "id"));
        return ResponseEntity.ok(ResponseRest.ok("Historial consultado correctamente", resultado));
    }

    private Pageable construirPagina(int page, int size, String... orden) {
        int tamanioSeguro = Math.min(Math.max(size, 1), TAMANIO_MAXIMO_PAGINA);
        return PageRequest.of(Math.max(page, 0), tamanioSeguro, Sort.by(orden).ascending());
    }
}
