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
public class AsientoLibroDiarioDTO {

    private Long asientoId;
    private LocalDate fecha;
    private String glosa;
    private BigDecimal totalDebe;
    private BigDecimal totalHaber;
    private boolean cuadrado;
    private List<LineaLibroDiarioDTO> lineas;
}