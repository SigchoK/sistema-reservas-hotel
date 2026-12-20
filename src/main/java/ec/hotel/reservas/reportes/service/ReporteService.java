package ec.hotel.reservas.reportes.service;

import ec.hotel.reservas.reportes.dto.HuespedReporteDTO;
import ec.hotel.reservas.reportes.dto.LibroDiarioReporteDTO;
import ec.hotel.reservas.reportes.dto.OcupacionReporteDTO;

import java.time.LocalDate;
import java.util.List;

public interface ReporteService {

    LibroDiarioReporteDTO obtenerLibroDiario(LocalDate desde, LocalDate hasta);

    List<HuespedReporteDTO> obtenerRegistroHuespedes(LocalDate desde, LocalDate hasta);

    OcupacionReporteDTO obtenerOcupacion(LocalDate desde, LocalDate hasta);
}