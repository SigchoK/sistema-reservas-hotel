package ec.hotel.reservas.clientes.controller;

import ec.hotel.reservas.clientes.dto.ClienteRequestDTO;
import ec.hotel.reservas.clientes.dto.ClienteResponseDTO;
import ec.hotel.reservas.clientes.service.ClienteService;
import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.habitaciones.dto.ReservaResponse;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/clientes")
@RequiredArgsConstructor
@Tag(name = "Clientes", description = "Registro, consulta paginada y actualización de clientes")
public class ClienteController {

    private final ClienteService clienteService;
    private final ReservaService reservaService;

    @GetMapping
    @Operation(
            summary = "Listar clientes",
            description = "Devuelve una lista paginada de clientes con filtro opcional por documento o nombre."
    )
    public ResponseEntity<ResponseRest<Page<ClienteResponseDTO>>> listar(
            @Parameter(description = "Número de página (base 0)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Cantidad de registros por página")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Filtro opcional por número de documento, nombres o apellidos")
            @RequestParam(required = false) String filtro
    ) {
        Page<ClienteResponseDTO> clientes = clienteService.listar(page, size, filtro);
        return ResponseEntity.ok(ResponseRest.ok("Clientes consultados exitosamente", clientes));
    }

    @PostMapping
    @Operation(
            summary = "Registrar un cliente",
            description = "Registra un nuevo cliente validando que la combinación de tipo y número de documento no exista."
    )
    public ResponseEntity<ResponseRest<ClienteResponseDTO>> crear(
            @Valid @RequestBody ClienteRequestDTO request
    ) {
        ClienteResponseDTO creado = clienteService.crear(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ResponseRest.created("Cliente registrado exitosamente", creado));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Consultar cliente por ID",
            description = "Obtiene el detalle de un cliente registrado a partir de su identificador."
    )
    public ResponseEntity<ResponseRest<ClienteResponseDTO>> obtenerPorId(
            @PathVariable Long id
    ) {
        ClienteResponseDTO cliente = clienteService.obtenerPorId(id);
        return ResponseEntity.ok(ResponseRest.ok("Cliente encontrado", cliente));
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Actualizar cliente",
            description = "Actualiza los datos de un cliente existente verificando que el documento no pertenezca a otro cliente."
    )
    public ResponseEntity<ResponseRest<ClienteResponseDTO>> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ClienteRequestDTO request
    ) {
        ClienteResponseDTO actualizado = clienteService.actualizar(id, request);
        return ResponseEntity.ok(ResponseRest.ok("Cliente actualizado exitosamente", actualizado));
    }

    @GetMapping("/{id}/reservas")
    @Operation(
            summary = "Consultar reservas de un cliente",
            description = "Valida la existencia del cliente y devuelve el historial paginado de sus reservas."
    )
    public ResponseEntity<ResponseRest<Page<ReservaResponse>>> listarReservas(
            @PathVariable Long id,
            @Parameter(description = "Número de página (base 0)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Cantidad de registros por página")
            @RequestParam(defaultValue = "10") int size
    ) {
        clienteService.obtenerPorId(id);
        int paginaSegura = Math.max(page, 0);
        int tamanioSeguro = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(paginaSegura, tamanioSeguro, Sort.by("fechaEntrada").descending());
        Page<ReservaResponse> reservas = reservaService.listar(null, id, null, null, pageable);
        return ResponseEntity.ok(ResponseRest.ok("Reservas del cliente consultadas exitosamente", reservas));
    }
}