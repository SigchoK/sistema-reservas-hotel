package ec.hotel.reservas.finanzas.model;

import ec.hotel.reservas.configuracion.model.CuentaContable;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Ingreso económico generado exclusivamente por el registro de un pago en facturación.
 */
@Entity
@Table(name = "ingreso")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ingreso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Pago que origina el ingreso. Se guarda como identificador mientras el módulo de facturación
     * (Issue #8) define la entidad Pago; en ese momento puede reemplazarse por una relación @OneToOne.
     */
    @Column(name = "pago_id", nullable = false, unique = true)
    private Long pagoId;

    /** Cuenta de activo (Caja, Bancos) donde ingresa el dinero. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_id", nullable = false)
    private CuentaContable cuenta;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asiento_id", nullable = false, unique = true)
    private AsientoContable asiento;

    @Column(name = "monto", nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;
}
