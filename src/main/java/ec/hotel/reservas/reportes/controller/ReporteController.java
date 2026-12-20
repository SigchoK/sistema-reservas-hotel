package ec.hotel.reservas.reportes.controller;

import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.reportes.dto.HuespedReporteDTO;
import ec.hotel.reservas.reportes.dto.LibroDiarioReporteDTO;
import ec.hotel.reservas.reportes.dto.OcupacionReporteDTO;
import ec.hotel.reservas.reportes.service.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/reportes")
@RequiredArgsConstructor
@Tag(name = "Reportes", description = "Reportes administrativos y contables consolidados de solo lectura")
public class ReporteController {

    private final ReporteService reporteService;

    @GetMapping("/libro-diario")
    @Operation(
            summary = "Generar reporte de libro diario",
            description = "Lista los asientos contables con sus líneas de debe y haber y totales consolidados, filtrable por rango de fechas."
    )
    public ResponseEntity<ResponseRest<LibroDiarioReporteDTO>> obtenerLibroDiario(
            @Parameter(description = "Fecha inicial del filtro (YYYY-MM-DD)", example = "2026-12-01")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final del filtro (YYYY-MM-DD)", example = "2026-12-31")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        LibroDiarioReporteDTO reporte = reporteService.obtenerLibroDiario(desde, hasta);
        return ResponseEntity.ok(ResponseRest.ok("Reporte de libro diario generado exitosamente", reporte));
    }

    @GetMapping("/huespedes")
    @Operation(
            summary = "Consultar registro de huéspedes",
            description = "Lista los huéspedes asociados a reservas con su documento, habitación asignada y fechas reales de ingreso y salida."
    )
    public ResponseEntity<ResponseRest<List<HuespedReporteDTO>>> obtenerRegistroHuespedes(
            @Parameter(description = "Fecha inicial del filtro (YYYY-MM-DD)", example = "2026-12-01")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final del filtro (YYYY-MM-DD)", example = "2026-12-31")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        List<HuespedReporteDTO> huespedes = reporteService.obtenerRegistroHuespedes(desde, hasta);
        return ResponseEntity.ok(ResponseRest.ok("Registro de huéspedes consultado exitosamente", huespedes));
    }

    @GetMapping("/ocupacion")
    @Operation(
            summary = "Generar reporte de ocupación de habitaciones",
            description = "Calcula las noches ocupadas y el porcentaje de ocupación global y por habitación en el rango de fechas solicitado."
    )
    public ResponseEntity<ResponseRest<OcupacionReporteDTO>> obtenerOcupacion(
            @Parameter(description = "Fecha inicial obligatoria (YYYY-MM-DD)", example = "2026-12-01", required = true)
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final obligatoria (YYYY-MM-DD)", example = "2026-12-31", required = true)
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        OcupacionReporteDTO ocupacion = reporteService.obtenerOcupacion(desde, hasta);
        return ResponseEntity.ok(ResponseRest.ok("Reporte de ocupación generado exitosamente", ocupacion));
    }
}