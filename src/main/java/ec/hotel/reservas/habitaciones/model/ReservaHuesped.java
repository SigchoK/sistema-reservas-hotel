package ec.hotel.reservas.habitaciones.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Entity
@Table(name = "reserva_huesped")
@Getter
@Setter
@NoArgsConstructor
public class ReservaHuesped {

    @EmbeddedId
    private ReservaHuespedId id;

    @MapsId("reservaId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reserva_id", nullable = false)
    private Reserva reserva;

    @MapsId("huespedId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "huesped_id", nullable = false)
    private Huesped huesped;

    @Column(name = "ingreso_real")
    private OffsetDateTime ingresoReal;

    @Column(name = "salida_real")
    private OffsetDateTime salidaReal;

    public ReservaHuesped(Reserva reserva, Huesped huesped) {
        this.id = new ReservaHuespedId(reserva.getId(), huesped.getId());
        this.reserva = reserva;
        this.huesped = huesped;
    }
}
