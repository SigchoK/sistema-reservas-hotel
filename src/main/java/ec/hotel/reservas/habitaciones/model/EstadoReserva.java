package ec.hotel.reservas.habitaciones.model;

import java.util.EnumSet;
import java.util.Set;

public enum EstadoReserva {
    PENDIENTE,
    CONFIRMADA,
    EN_CURSO,
    FINALIZADA,
    CANCELADA;

    /** Estados que ocupan la habitación y la excluyen de la disponibilidad. */
    public static final Set<EstadoReserva> OCUPAN_HABITACION = EnumSet.of(CONFIRMADA, EN_CURSO);
}
