package ec.hotel.reservas.reportes.dto;

import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HabitacionOcupacionDTO {

    private Long habitacionId;
    private String codigo;
    private String tipo;
    private EstadoHabitacion estado;
    private int cantidadReservas;
    private long nochesOcupadas;
    private BigDecimal porcentajeOcupacion;
}