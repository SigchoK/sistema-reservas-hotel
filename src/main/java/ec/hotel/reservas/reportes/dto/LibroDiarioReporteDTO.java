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
public class LibroDiarioReporteDTO {

    private LocalDate desde;
    private LocalDate hasta;
    private int cantidadAsientos;
    private BigDecimal totalDebe;
    private BigDecimal totalHaber;
    private boolean cuadrado;
    private List<AsientoLibroDiarioDTO> asientos;
}