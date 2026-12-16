package ec.hotel.reservas.habitaciones.service;

import ec.hotel.reservas.habitaciones.dto.HabitacionRequest;
import ec.hotel.reservas.habitaciones.dto.HabitacionResponse;
import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface HabitacionService {

    Page<HabitacionResponse> listar(EstadoHabitacion estado, String tipo, Pageable pageable);

    HabitacionResponse obtenerPorId(Long id);

    HabitacionResponse crear(HabitacionRequest request);

    HabitacionResponse actualizar(Long id, HabitacionRequest request);

    Page<HabitacionResponse> consultarDisponibilidad(LocalDate entrada, LocalDate salida, Pageable pageable);
}
