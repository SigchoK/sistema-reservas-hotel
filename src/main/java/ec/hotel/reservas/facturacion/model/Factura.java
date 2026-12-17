package ec.hotel.reservas.facturacion.model;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.habitaciones.model.Reserva;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "factura")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Factura {

    static final int ESCALA_MONETARIA = 2;
    private static final BigDecimal CIEN = new BigDecimal("100");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reserva_id", nullable = false, unique = true)
    private Reserva reserva;

    @Column(name = "numero", nullable = false, unique = true, length = 50)
    private String numero;

    @Column(name = "fecha_emision", nullable = false)
    private LocalDate fechaEmision;

    @Column(name = "subtotal", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "impuesto", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal impuesto = BigDecimal.ZERO;

    @Column(name = "total", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal total = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 30)
    @Builder.Default
    private EstadoFactura estado = EstadoFactura.EMITIDA;

    @OneToMany(mappedBy = "factura", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @Setter(AccessLevel.NONE)
    private List<DetalleFactura> detalles = new ArrayList<>();

    /** Los pagos se persisten desde su propio repositorio; esta colección solo refleja la relación. */
    @OneToMany(mappedBy = "factura")
    @Builder.Default
    @Setter(AccessLevel.NONE)
    private List<Pago> pagos = new ArrayList<>();

    public void agregarDetalle(DetalleFactura detalle) {
        detalle.setFactura(this);
        this.detalles.add(detalle);
    }

    /** Calcula subtotal (suma de detalles), impuesto según el porcentaje indicado y total. */
    public void calcularTotales(BigDecimal porcentajeImpuesto) {
        if (detalles.isEmpty()) {
            throw new BusinessException("La factura debe tener al menos un detalle");
        }
        this.subtotal = detalles.stream()
                .map(DetalleFactura::calcularSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(ESCALA_MONETARIA, RoundingMode.HALF_UP);
        this.impuesto = subtotal.multiply(porcentajeImpuesto)
                .divide(CIEN, ESCALA_MONETARIA, RoundingMode.HALF_UP);
        this.total = subtotal.add(impuesto);
    }

    public BigDecimal totalPagado() {
        return pagos.stream().map(Pago::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal calcularSaldo() {
        return total.subtract(totalPagado());
    }

    /** Valida que el monto sea mayor a 0 y no supere el saldo pendiente. */
    public void validarMontoPago(BigDecimal monto) {
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("El monto del pago debe ser mayor a 0");
        }
        BigDecimal saldo = calcularSaldo();
        if (monto.compareTo(saldo) > 0) {
            throw new BusinessException("El monto del pago (" + monto + ") supera el saldo pendiente de la factura ("
                    + saldo + ")");
        }
    }

    /** Asocia el pago y actualiza el estado: PAGADA si el saldo llega a 0, PAGO_PARCIAL en otro caso. */
    public void aplicarPago(Pago pago) {
        pago.setFactura(this);
        this.pagos.add(pago);
        this.estado = calcularSaldo().compareTo(BigDecimal.ZERO) <= 0
                ? EstadoFactura.PAGADA
                : EstadoFactura.PAGO_PARCIAL;
    }
}
