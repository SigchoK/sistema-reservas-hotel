package ec.hotel.reservas.finanzas.model;

import ec.hotel.reservas.configuracion.model.CuentaContable;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "linea_asiento")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LineaAsiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asiento_id", nullable = false)
    private AsientoContable asiento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_id", nullable = false)
    private CuentaContable cuenta;

    @Column(name = "debe", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal debe = BigDecimal.ZERO;

    @Column(name = "haber", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal haber = BigDecimal.ZERO;

    public static LineaAsiento alDebe(CuentaContable cuenta, BigDecimal monto) {
        return LineaAsiento.builder().cuenta(cuenta).debe(monto).haber(BigDecimal.ZERO).build();
    }

    public static LineaAsiento alHaber(CuentaContable cuenta, BigDecimal monto) {
        return LineaAsiento.builder().cuenta(cuenta).debe(BigDecimal.ZERO).haber(monto).build();
    }

    /** La línea debe registrar un valor positivo en el debe o en el haber, nunca en ambos simultáneamente. */
    public boolean tieneValorValido() {
        if (debe == null || haber == null || debe.signum() < 0 || haber.signum() < 0) {
            return false;
        }
        return debe.signum() > 0 ^ haber.signum() > 0;
    }
}
