package ec.hotel.reservas.finanzas.model;

import ec.hotel.reservas.compartido.exception.BusinessException;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Registro contable de una operación bajo partida doble.
 * Las líneas se agregan únicamente mediante {@link #agregarLinea(LineaAsiento)} para garantizar sus reglas.
 */
@Entity
@Table(name = "asiento_contable")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AsientoContable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @Column(name = "glosa", nullable = false, length = 250)
    private String glosa;

    @OneToMany(mappedBy = "asiento", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @Setter(AccessLevel.NONE)
    private List<LineaAsiento> lineas = new ArrayList<>();

    /**
     * Agrega una línea validando que registre un valor positivo solo en el debe o solo en el haber.
     */
    public void agregarLinea(LineaAsiento linea) {
        if (!linea.tieneValorValido()) {
            throw new BusinessException(
                    "Cada línea del asiento debe registrar un valor positivo solo en el debe o solo en el haber");
        }
        linea.setAsiento(this);
        this.lineas.add(linea);
    }

    public BigDecimal totalDebe() {
        return lineas.stream().map(LineaAsiento::getDebe).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal totalHaber() {
        return lineas.stream().map(LineaAsiento::getHaber).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Un asiento está cuadrado cuando tiene líneas y la suma del debe es igual a la suma del haber. */
    public boolean estaCuadrado() {
        return !lineas.isEmpty() && totalDebe().compareTo(totalHaber()) == 0;
    }
}
