package ec.hotel.reservas.habitaciones.model;

import ec.hotel.reservas.configuracion.model.Usuario;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;

@Entity
@Table(
        name = "historial_reserva",
        indexes = @Index(name = "idx_historial_reserva_reserva", columnList = "reserva_id")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HistorialReserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reserva_id", nullable = false)
    private Reserva reserva;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(name = "accion", nullable = false, length = 100)
    private AccionReserva accion;

    /** En PostgreSQL se persiste como JSONB. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "detalle", nullable = false)
    private Map<String, Object> detalle;

    @Column(name = "fecha_hora", nullable = false)
    private OffsetDateTime fechaHora;
}
