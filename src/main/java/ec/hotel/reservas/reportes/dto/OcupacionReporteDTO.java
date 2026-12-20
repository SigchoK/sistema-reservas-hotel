package ec.hotel.reservas.reportes.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OcupacionReporteDTO {

    private LocalDate desde;
    private LocalDate hasta;
    private long diasEvaluados;
    private int totalHabitaciones;
    private int habitacionesOperativas;
    private int habitacionesFueraDeServicio;
    private int habitacionesConReservas;
    private long nochesDisponibles;
    private long nochesOcupadas;
    private BigDecimal porcentajeOcupacion;
    private List<HabitacionOcupacionDTO> detalleHabitaciones;
}