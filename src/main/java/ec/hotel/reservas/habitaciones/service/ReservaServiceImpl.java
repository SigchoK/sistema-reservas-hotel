package ec.hotel.reservas.habitaciones.service;

import ec.hotel.reservas.clientes.model.Cliente;
import ec.hotel.reservas.clientes.repository.ClienteRepository;
import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.habitaciones.dto.HistorialReservaResponse;
import ec.hotel.reservas.habitaciones.dto.HuespedReservaResponse;
import ec.hotel.reservas.habitaciones.dto.ReservaDetalleResponse;
import ec.hotel.reservas.habitaciones.dto.ReservaHuespedesRequest;
import ec.hotel.reservas.habitaciones.dto.ReservaRequest;
import ec.hotel.reservas.habitaciones.dto.ReservaResponse;
import ec.hotel.reservas.habitaciones.dto.ReservaUpdateRequest;
import ec.hotel.reservas.habitaciones.model.AccionReserva;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.model.Habitacion;
import ec.hotel.reservas.habitaciones.model.Huesped;
import ec.hotel.reservas.habitaciones.model.Reserva;
import ec.hotel.reservas.habitaciones.model.ReservaHuesped;
import ec.hotel.reservas.habitaciones.repository.HabitacionRepository;
import ec.hotel.reservas.habitaciones.repository.ReservaRepository;
import ec.hotel.reservas.habitaciones.repository.ReservaSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReservaServiceImpl implements ReservaService {

    private final ReservaRepository reservaRepository;
    private final HabitacionRepository habitacionRepository;
    private final ClienteRepository clienteRepository;
    private final HuespedService huespedService;
    private final HistorialReservaService historialReservaService;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public Page<ReservaResponse> listar(EstadoReserva estado, Long clienteId, LocalDate desde, LocalDate hasta,
                                        Pageable pageable) {
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw new BusinessException("La fecha 'hasta' no puede ser anterior a la fecha 'desde'");
        }
        Specification<Reserva> filtro = Specification.unrestricted();
        if (estado != null) {
            filtro = filtro.and(ReservaSpecifications.conEstado(estado));
        }
        if (clienteId != null) {
            filtro = filtro.and(ReservaSpecifications.conCliente(clienteId));
        }
        if (desde != null) {
            filtro = filtro.and(ReservaSpecifications.desde(desde));
        }
        if (hasta != null) {
            filtro = filtro.and(ReservaSpecifications.hasta(hasta));
        }
        return reservaRepository.findAll(filtro, pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ReservaDetalleResponse obtenerPorId(Long id) {
        return toDetalle(buscarDetallePorId(id));
    }

    @Override
    @Transactional
    public ReservaResponse registrarConfirmada(ReservaRequest request) {
        Habitacion habitacion = buscarHabitacionConBloqueo(request.habitacionId());
        validarDatosReserva(habitacion, request.fechaEntrada(), request.fechaSalida(), request.cantidadHuespedes());
        validarSinSolapamiento(habitacion.getId(), request.fechaEntrada(), request.fechaSalida(), null);
        return registrar(request, habitacion, EstadoReserva.CONFIRMADA);
    }

    @Override
    @Transactional
    public ReservaResponse registrarPendiente(ReservaRequest request) {
        Habitacion habitacion = buscarHabitacion(request.habitacionId());
        validarDatosReserva(habitacion, request.fechaEntrada(), request.fechaSalida(), request.cantidadHuespedes());
        return registrar(request, habitacion, EstadoReserva.PENDIENTE);
    }

    @Override
    @Transactional
    public ReservaResponse actualizar(Long id, ReservaUpdateRequest request) {
        Reserva reserva = buscarPorId(id);
        if (!reserva.esModificable()) {
            throw new ConflictException("No se puede modificar una reserva en estado " + reserva.getEstado());
        }
        if (request.cantidadHuespedes() < reserva.getHuespedes().size()) {
            throw new BusinessException("La cantidad de huéspedes no puede ser menor a los huéspedes ya asociados ("
                    + reserva.getHuespedes().size() + ")");
        }

        boolean confirmada = reserva.getEstado() == EstadoReserva.CONFIRMADA;
        Habitacion habitacion = confirmada
                ? buscarHabitacionConBloqueo(request.habitacionId())
                : buscarHabitacion(request.habitacionId());
        validarDatosReserva(habitacion, request.fechaEntrada(), request.fechaSalida(), request.cantidadHuespedes());
        if (confirmada) {
            validarSinSolapamiento(habitacion.getId(), request.fechaEntrada(), request.fechaSalida(), reserva.getId());
        }

        Map<String, Object> anterior = resumen(reserva);
        reserva.setHabitacion(habitacion);
        reserva.setFechaEntrada(request.fechaEntrada());
        reserva.setFechaSalida(request.fechaSalida());
        reserva.setCantidadHuespedes(request.cantidadHuespedes());
        reserva.setTarifaPactada(habitacion.getTarifa());
        Reserva guardada = reservaRepository.save(reserva);

        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("anterior", anterior);
        detalle.put("nuevo", resumen(guardada));
        historialReservaService.registrar(guardada, AccionReserva.MODIFICACION, detalle);
        return toResponse(guardada);
    }

    @Override
    @Transactional
    public ReservaResponse confirmar(Long id) {
        Reserva reserva = buscarPorId(id);
        if (reserva.getEstado() == EstadoReserva.PENDIENTE) {
            Habitacion habitacion = buscarHabitacionConBloqueo(reserva.getHabitacion().getId());
            validarHabitacionOperativa(habitacion);
            validarSinSolapamiento(habitacion.getId(), reserva.getFechaEntrada(), reserva.getFechaSalida(), reserva.getId());
        }
        reserva.confirmar();
        return cambiarEstado(reserva, AccionReserva.CONFIRMACION, EstadoReserva.PENDIENTE);
    }

    @Override
    @Transactional
    public ReservaResponse cancelar(Long id) {
        Reserva reserva = buscarPorId(id);
        EstadoReserva estadoAnterior = reserva.getEstado();
        reserva.cancelar();
        return cambiarEstado(reserva, AccionReserva.CANCELACION, estadoAnterior);
    }

    @Override
    @Transactional
    public ReservaDetalleResponse actualizarHuespedes(Long id, ReservaHuespedesRequest request) {
        Reserva reserva = buscarDetallePorId(id);
        if (!reserva.esModificable()) {
            throw new ConflictException("No se pueden modificar los huéspedes de una reserva en estado " + reserva.getEstado());
        }

        Map<Long, Huesped> huespedes = new LinkedHashMap<>();
        request.huespedes().forEach(h -> {
            Huesped huesped = huespedService.obtenerORegistrar(h);
            if (huespedes.putIfAbsent(huesped.getId(), huesped) != null) {
                throw new BusinessException("El huésped " + huesped.getTipoDocumento() + " "
                        + huesped.getNumeroDocumento() + " está repetido en la solicitud");
            }
        });
        if (huespedes.size() > reserva.getCantidadHuespedes()) {
            throw new BusinessException("La reserva admite " + reserva.getCantidadHuespedes()
                    + " huésped(es) y se enviaron " + huespedes.size());
        }

        reserva.reemplazarHuespedes(huespedes.values());
        Reserva guardada = reservaRepository.save(reserva);
        historialReservaService.registrar(guardada, AccionReserva.ACTUALIZACION_HUESPEDES,
                Map.of("huespedIds", List.copyOf(huespedes.keySet())));
        return toDetalle(guardada);
    }

    @Override
    @Transactional
    public ReservaDetalleResponse registrarEntrada(Long id) {
        Reserva reserva = buscarDetallePorId(id);
        OffsetDateTime momento = OffsetDateTime.now(clock);
        reserva.registrarEntrada(momento);
        Reserva guardada = reservaRepository.save(reserva);
        historialReservaService.registrar(guardada, AccionReserva.ENTRADA, Map.of(
                "estadoAnterior", EstadoReserva.CONFIRMADA.name(),
                "estadoNuevo", guardada.getEstado().name(),
                "ingresoReal", momento.toString()));
        return toDetalle(guardada);
    }

    @Override
    @Transactional
    public ReservaDetalleResponse registrarSalida(Long id) {
        Reserva reserva = buscarDetallePorId(id);
        OffsetDateTime momento = OffsetDateTime.now(clock);
        reserva.registrarSalida(momento);
        Reserva guardada = reservaRepository.save(reserva);
        historialReservaService.registrar(guardada, AccionReserva.SALIDA, Map.of(
                "estadoAnterior", EstadoReserva.EN_CURSO.name(),
                "estadoNuevo", guardada.getEstado().name(),
                "salidaReal", momento.toString()));
        return toDetalle(guardada);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<HistorialReservaResponse> consultarHistorial(Long id, Pageable pageable) {
        if (!reservaRepository.existsById(id)) {
            throw new ResourceNotFoundException("Reserva no encontrada con id: " + id);
        }
        return historialReservaService.listarPorReserva(id, pageable);
    }

    private ReservaResponse registrar(ReservaRequest request, Habitacion habitacion, EstadoReserva estado) {
        Cliente cliente = clienteRepository.findById(request.clienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado con id: " + request.clienteId()));

        Reserva reserva = Reserva.builder()
                .cliente(cliente)
                .habitacion(habitacion)
                .fechaEntrada(request.fechaEntrada())
                .fechaSalida(request.fechaSalida())
                .cantidadHuespedes(request.cantidadHuespedes())
                .tarifaPactada(habitacion.getTarifa())
                .estado(estado)
                .build();

        Reserva guardada = reservaRepository.save(reserva);
        historialReservaService.registrar(guardada, AccionReserva.CREACION, resumen(guardada));
        return toResponse(guardada);
    }

    private ReservaResponse cambiarEstado(Reserva reserva, AccionReserva accion, EstadoReserva estadoAnterior) {
        Reserva guardada = reservaRepository.save(reserva);
        historialReservaService.registrar(guardada, accion, Map.of(
                "estadoAnterior", estadoAnterior.name(),
                "estadoNuevo", guardada.getEstado().name()));
        return toResponse(guardada);
    }

    private void validarDatosReserva(Habitacion habitacion, LocalDate entrada, LocalDate salida, Integer cantidadHuespedes) {
        if (entrada == null || salida == null) {
            throw new BusinessException("Las fechas de entrada y salida son obligatorias");
        }
        if (!salida.isAfter(entrada)) {
            throw new BusinessException("La fecha de salida debe ser posterior a la fecha de entrada");
        }
        if (entrada.isBefore(LocalDate.now(clock))) {
            throw new BusinessException("La fecha de entrada no puede ser anterior a la fecha actual");
        }
        if (cantidadHuespedes == null || cantidadHuespedes <= 0) {
            throw new BusinessException("La cantidad de huéspedes debe ser mayor a 0");
        }
        if (cantidadHuespedes > habitacion.getCapacidad()) {
            throw new BusinessException("La cantidad de huéspedes (" + cantidadHuespedes
                    + ") supera la capacidad de la habitación (" + habitacion.getCapacidad() + ")");
        }
        validarHabitacionOperativa(habitacion);
    }

    private void validarHabitacionOperativa(Habitacion habitacion) {
        if (!habitacion.estaOperativa()) {
            throw new BusinessException("La habitación " + habitacion.getCodigo() + " no está operativa");
        }
    }

    private void validarSinSolapamiento(Long habitacionId, LocalDate entrada, LocalDate salida, Long reservaIdExcluida) {
        if (reservaRepository.existeSolapamiento(habitacionId, EstadoReserva.OCUPAN_HABITACION,
                entrada, salida, reservaIdExcluida)) {
            throw new ConflictException("La habitación no está disponible para el período solicitado");
        }
    }

    private Reserva buscarPorId(Long id) {
        return reservaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada con id: " + id));
    }

    private Reserva buscarDetallePorId(Long id) {
        return reservaRepository.findDetalleById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada con id: " + id));
    }

    private Habitacion buscarHabitacion(Long id) {
        return habitacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Habitación no encontrada con id: " + id));
    }

    private Habitacion buscarHabitacionConBloqueo(Long id) {
        return habitacionRepository.findConBloqueoById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Habitación no encontrada con id: " + id));
    }

    /** Fotografía de los datos de la reserva para el detalle del historial. */
    private Map<String, Object> resumen(Reserva reserva) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("estado", reserva.getEstado().name());
        datos.put("habitacionId", reserva.getHabitacion().getId());
        datos.put("fechaEntrada", reserva.getFechaEntrada().toString());
        datos.put("fechaSalida", reserva.getFechaSalida().toString());
        datos.put("cantidadHuespedes", reserva.getCantidadHuespedes());
        datos.put("tarifaPactada", reserva.getTarifaPactada().toPlainString());
        return datos;
    }

    private ReservaResponse toResponse(Reserva reserva) {
        return new ReservaResponse(
                reserva.getId(),
                reserva.getCliente().getId(),
                reserva.getHabitacion().getId(),
                reserva.getFechaEntrada(),
                reserva.getFechaSalida(),
                reserva.getCantidadHuespedes(),
                reserva.getTarifaPactada(),
                reserva.getEstado()
        );
    }

    private ReservaDetalleResponse toDetalle(Reserva reserva) {
        List<HuespedReservaResponse> huespedes = reserva.getHuespedes().stream()
                .sorted(Comparator.comparing(rh -> rh.getHuesped().getId()))
                .map(this::toHuespedResponse)
                .toList();
        return new ReservaDetalleResponse(
                reserva.getId(),
                reserva.getCliente().getId(),
                reserva.getHabitacion().getId(),
                reserva.getFechaEntrada(),
                reserva.getFechaSalida(),
                reserva.getCantidadHuespedes(),
                reserva.getTarifaPactada(),
                reserva.getEstado(),
                huespedes
        );
    }

    private HuespedReservaResponse toHuespedResponse(ReservaHuesped reservaHuesped) {
        Huesped huesped = reservaHuesped.getHuesped();
        return new HuespedReservaResponse(
                huesped.getId(),
                huesped.getTipoDocumento(),
                huesped.getNumeroDocumento(),
                huesped.getNombres(),
                huesped.getApellidos(),
                reservaHuesped.getIngresoReal(),
                reservaHuesped.getSalidaReal()
        );
    }
}
