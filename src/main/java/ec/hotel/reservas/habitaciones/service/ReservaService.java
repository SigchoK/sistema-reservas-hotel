package ec.hotel.reservas.habitaciones.service;

import ec.hotel.reservas.habitaciones.dto.HistorialReservaResponse;
import ec.hotel.reservas.habitaciones.dto.ReservaDetalleResponse;
import ec.hotel.reservas.habitaciones.dto.ReservaHuespedesRequest;
import ec.hotel.reservas.habitaciones.dto.ReservaRequest;
import ec.hotel.reservas.habitaciones.dto.ReservaResponse;
import ec.hotel.reservas.habitaciones.dto.ReservaUpdateRequest;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface ReservaService {

    Page<ReservaResponse> listar(EstadoReserva estado, Long clienteId, LocalDate desde, LocalDate hasta, Pageable pageable);

    ReservaDetalleResponse obtenerPorId(Long id);

    /** Registra la reserva directamente en estado CONFIRMADA si la habitación está disponible. */
    ReservaResponse registrarConfirmada(ReservaRequest request);

    /** Registra la reserva en estado PENDIENTE; la disponibilidad se verifica al confirmarla. */
    ReservaResponse registrarPendiente(ReservaRequest request);

    ReservaResponse actualizar(Long id, ReservaUpdateRequest request);

    ReservaResponse confirmar(Long id);

    ReservaResponse cancelar(Long id);

    ReservaDetalleResponse actualizarHuespedes(Long id, ReservaHuespedesRequest request);

    ReservaDetalleResponse registrarEntrada(Long id);

    ReservaDetalleResponse registrarSalida(Long id);

    Page<HistorialReservaResponse> consultarHistorial(Long id, Pageable pageable);
}
