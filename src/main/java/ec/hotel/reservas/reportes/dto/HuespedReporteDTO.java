package ec.hotel.reservas.reportes.dto;

import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HuespedReporteDTO {

    private Long reservaId;
    private Long huespedId;
    private String tipoDocumento;
    private String numeroDocumento;
    private String nombres;
    private String apellidos;
    private Long habitacionId;
    private String habitacionCodigo;
    private String habitacionTipo;
    private LocalDate fechaEntrada;
    private LocalDate fechaSalida;
    private EstadoReserva estadoReserva;
    private OffsetDateTime ingresoReal;
    private OffsetDateTime salidaReal;
}