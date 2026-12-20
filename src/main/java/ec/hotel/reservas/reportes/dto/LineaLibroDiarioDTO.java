package ec.hotel.reservas.reportes.dto;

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
public class LineaLibroDiarioDTO {

    private Long lineaId;
    private Long cuentaId;
    private String cuentaCodigo;
    private String cuentaNombre;
    private BigDecimal debe;
    private BigDecimal haber;
}