package ec.hotel.reservas.habitaciones.model;

/**
 * Estado físico de la habitación. La ocupación o reserva NO se persiste aquí:
 * se deriva de las reservas vigentes para el rango de fechas consultado.
 */
public enum EstadoHabitacion {
    OPERATIVA,
    FUERA_DE_SERVICIO
}
