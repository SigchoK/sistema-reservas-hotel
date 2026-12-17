package ec.hotel.reservas.facturacion.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Solo se recibe la reserva: el detalle, el impuesto y los totales los calcula el sistema.
 */
public record FacturaRequest(
        @NotNull(message = "La reserva es obligatoria")
        Long reservaId
) {
}
