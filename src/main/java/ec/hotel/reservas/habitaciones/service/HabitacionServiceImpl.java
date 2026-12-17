package ec.hotel.reservas.habitaciones.service;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.habitaciones.dto.HabitacionRequest;
import ec.hotel.reservas.habitaciones.dto.HabitacionResponse;
import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.model.Habitacion;
import ec.hotel.reservas.habitaciones.repository.HabitacionRepository;
import ec.hotel.reservas.habitaciones.repository.HabitacionSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class HabitacionServiceImpl implements HabitacionService {

    private final HabitacionRepository habitacionRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<HabitacionResponse> listar(EstadoHabitacion estado, String tipo, Pageable pageable) {
        Specification<Habitacion> filtro = Specification.unrestricted();
        if (estado != null) {
            filtro = filtro.and(HabitacionSpecifications.conEstado(estado));
        }
        if (tipo != null && !tipo.isBlank()) {
            filtro = filtro.and(HabitacionSpecifications.conTipo(tipo));
        }
        return habitacionRepository.findAll(filtro, pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public HabitacionResponse obtenerPorId(Long id) {
        return toResponse(buscarEntidadPorId(id));
    }

    @Override
    @Transactional
    public HabitacionResponse crear(HabitacionRequest request) {
        validarReglasNegocio(request);
        String codigo = normalizarCodigo(request.codigo());

        if (habitacionRepository.existsByCodigoIgnoreCase(codigo)) {
            throw new ConflictException("Ya existe una habitación con código: " + codigo);
        }

        Habitacion habitacion = Habitacion.builder()
                .codigo(codigo)
                .tipo(request.tipo().trim())
                .capacidad(request.capacidad())
                .tarifa(request.tarifa())
                .estado(request.estado() != null ? request.estado() : EstadoHabitacion.OPERATIVA)
                .build();

        return toResponse(habitacionRepository.save(habitacion));
    }

    @Override
    @Transactional
    public HabitacionResponse actualizar(Long id, HabitacionRequest request) {
        Habitacion habitacion = buscarEntidadPorId(id);
        validarReglasNegocio(request);
        String codigo = normalizarCodigo(request.codigo());

        if (habitacionRepository.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
            throw new ConflictException("Ya existe otra habitación con código: " + codigo);
        }

        habitacion.setCodigo(codigo);
        habitacion.setTipo(request.tipo().trim());
        habitacion.setCapacidad(request.capacidad());
        habitacion.setTarifa(request.tarifa());
        if (request.estado() != null) {
            habitacion.setEstado(request.estado());
        }

        return toResponse(habitacionRepository.save(habitacion));
    }

    /**
     * Devuelve las habitaciones OPERATIVAS sin reservas CONFIRMADA o EN_CURSO que se crucen con el rango.
     * La disponibilidad se calcula al consultar; no se guarda en la habitación.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<HabitacionResponse> consultarDisponibilidad(LocalDate entrada, LocalDate salida, Pageable pageable) {
        validarRangoFechas(entrada, salida);
        return habitacionRepository.findDisponibles(EstadoHabitacion.OPERATIVA, EstadoReserva.OCUPAN_HABITACION,
                        entrada, salida, pageable)
                .map(this::toResponse);
    }

    private Habitacion buscarEntidadPorId(Long id) {
        return habitacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Habitación no encontrada con id: " + id));
    }

    /** Defensa de dominio: el servicio puede invocarse sin pasar por la validación del controlador. */
    private void validarReglasNegocio(HabitacionRequest request) {
        if (request.capacidad() == null || request.capacidad() <= 0) {
            throw new BusinessException("La capacidad de la habitación debe ser mayor a 0");
        }
        if (request.tarifa() == null || request.tarifa().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("La tarifa de la habitación debe ser mayor a 0");
        }
    }

    private void validarRangoFechas(LocalDate entrada, LocalDate salida) {
        if (entrada == null || salida == null) {
            throw new BusinessException("Las fechas de entrada y salida son obligatorias");
        }
        if (!salida.isAfter(entrada)) {
            throw new BusinessException("La fecha de salida debe ser posterior a la fecha de entrada");
        }
    }

    private String normalizarCodigo(String codigo) {
        return codigo.trim().toUpperCase();
    }

    private HabitacionResponse toResponse(Habitacion habitacion) {
        return new HabitacionResponse(
                habitacion.getId(),
                habitacion.getCodigo(),
                habitacion.getTipo(),
                habitacion.getCapacidad(),
                habitacion.getTarifa(),
                habitacion.getEstado()
        );
    }
}
