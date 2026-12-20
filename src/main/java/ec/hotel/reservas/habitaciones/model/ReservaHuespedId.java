package ec.hotel.reservas.habitaciones.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class ReservaHuespedId implements Serializable {

    @Column(name = "reserva_id")
    private Long reservaId;

    @Column(name = "huesped_id")
    private Long huespedId;
}
