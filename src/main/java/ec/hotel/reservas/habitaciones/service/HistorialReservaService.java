package ec.hotel.reservas.habitaciones.service;

import ec.hotel.reservas.habitaciones.dto.HistorialReservaResponse;
import ec.hotel.reservas.habitaciones.model.AccionReserva;
import ec.hotel.reservas.habitaciones.model.Reserva;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Map;

public interface HistorialReservaService {

    /** Se ejecuta dentro de la transacción de quien lo invoca: si la operación falla, no queda historial. */
    void registrar(Reserva reserva, AccionReserva accion, Map<String, Object> detalle);

    Page<HistorialReservaResponse> listarPorReserva(Long reservaId, Pageable pageable);
}
