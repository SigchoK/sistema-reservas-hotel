package ec.hotel.reservas.habitaciones.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ReservaHuespedesRequest(

        @NotEmpty(message = "Debe enviar al menos un huésped")
        List<@Valid HuespedRequest> huespedes
) {
}
