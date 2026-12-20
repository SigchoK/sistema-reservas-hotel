package ec.hotel.reservas.habitaciones.service;

import ec.hotel.reservas.habitaciones.dto.HuespedRequest;
import ec.hotel.reservas.habitaciones.model.Huesped;

import java.util.Optional;

/**
 * API interna del módulo, pensada para el motor de reservas (Issue #6).
 * Devuelve entidades porque se usan para asociarlas a la reserva; nunca se exponen en un controlador.
 */
public interface HuespedService {

    Optional<Huesped> buscarPorDocumento(String tipoDocumento, String numeroDocumento);

    Huesped obtenerORegistrar(HuespedRequest request);
}
