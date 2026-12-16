package ec.hotel.reservas.habitaciones.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "huesped",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_huesped_tipo_numero_documento",
                        columnNames = {"tipo_documento", "numero_documento"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Huesped {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tipo_documento", nullable = false, length = 30)
    private String tipoDocumento;

    @Column(name = "numero_documento", nullable = false, length = 30)
    private String numeroDocumento;

    @Column(name = "nombres", nullable = false, length = 100)
    private String nombres;

    @Column(name = "apellidos", nullable = false, length = 100)
    private String apellidos;
}
