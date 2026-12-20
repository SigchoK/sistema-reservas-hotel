package ec.hotel.reservas.reportes.service;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.finanzas.model.AsientoContable;
import ec.hotel.reservas.finanzas.model.LineaAsiento;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.model.Habitacion;
import ec.hotel.reservas.habitaciones.model.Reserva;
import ec.hotel.reservas.habitaciones.model.ReservaHuesped;
import ec.hotel.reservas.reportes.dto.AsientoLibroDiarioDTO;
import ec.hotel.reservas.reportes.dto.HabitacionOcupacionDTO;
import ec.hotel.reservas.reportes.dto.HuespedReporteDTO;
import ec.hotel.reservas.reportes.dto.LibroDiarioReporteDTO;
import ec.hotel.reservas.reportes.dto.LineaLibroDiarioDTO;
import ec.hotel.reservas.reportes.dto.OcupacionReporteDTO;
import ec.hotel.reservas.reportes.repository.ReporteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReporteServiceImpl implements ReporteService {

    private static final BigDecimal CERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final BigDecimal CIEN = BigDecimal.valueOf(100);
    private static final Set<EstadoReserva> ESTADOS_OCUPACION = EnumSet.of(
            EstadoReserva.CONFIRMADA,
            EstadoReserva.EN_CURSO,
            EstadoReserva.FINALIZADA
    );

    private final ReporteRepository reporteRepository;

    @Override
    public LibroDiarioReporteDTO obtenerLibroDiario(LocalDate desde, LocalDate hasta) {
        validarRangoOpcional(desde, hasta);

        List<AsientoContable> asientos = reporteRepository.buscarAsientosParaLibroDiario(desde, hasta);

        List<AsientoLibroDiarioDTO> asientosDTO = asientos.stream()
                .map(this::toAsientoDTO)
                .toList();

        BigDecimal totalDebe = asientosDTO.stream()
                .map(AsientoLibroDiarioDTO::getTotalDebe)
                .reduce(CERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalHaber = asientosDTO.stream()
                .map(AsientoLibroDiarioDTO::getTotalHaber)
                .reduce(CERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        boolean cuadrado = totalDebe.compareTo(totalHaber) == 0
                && asientosDTO.stream().allMatch(AsientoLibroDiarioDTO::isCuadrado);

        return LibroDiarioReporteDTO.builder()
                .desde(desde)
                .hasta(hasta)
                .cantidadAsientos(asientosDTO.size())
                .totalDebe(totalDebe)
                .totalHaber(totalHaber)
                .cuadrado(cuadrado)
                .asientos(asientosDTO)
                .build();
    }

    @Override
    public List<HuespedReporteDTO> obtenerRegistroHuespedes(LocalDate desde, LocalDate hasta) {
        validarRangoOpcional(desde, hasta);

        return reporteRepository.buscarHuespedesConReserva(desde, hasta).stream()
                .map(this::toHuespedDTO)
                .toList();
    }

    @Override
    public OcupacionReporteDTO obtenerOcupacion(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null) {
            throw new BusinessException("Las fechas 'desde' y 'hasta' son obligatorias para el reporte de ocupación");
        }
        if (hasta.isBefore(desde)) {
            throw new BusinessException("La fecha 'hasta' no puede ser anterior a la fecha 'desde'");
        }

        long diasEvaluados = ChronoUnit.DAYS.between(desde, hasta) + 1;
        LocalDate finExclusivo = hasta.plusDays(1);

        List<Habitacion> habitaciones = reporteRepository.listarHabitaciones();
        List<Reserva> reservas = reporteRepository.buscarReservasParaOcupacion(desde, hasta, ESTADOS_OCUPACION);

        Map<Long, List<Reserva>> reservasPorHabitacion = reservas.stream()
                .collect(Collectors.groupingBy(r -> r.getHabitacion().getId()));

        List<HabitacionOcupacionDTO> detalle = new ArrayList<>();
        int operativas = 0;
        int conReservas = 0;
        long totalNochesOcupadas = 0;

        for (Habitacion habitacion : habitaciones) {
            if (habitacion.estaOperativa()) {
                operativas++;
            }

            List<Reserva> reservasHab = reservasPorHabitacion.getOrDefault(habitacion.getId(), List.of());
            if (!reservasHab.isEmpty()) {
                conReservas++;
            }

            long nochesOcupadasHab = calcularNochesOcupadas(reservasHab, desde, finExclusivo);
            totalNochesOcupadas += nochesOcupadasHab;

            BigDecimal porcentajeHab = calcularPorcentaje(nochesOcupadasHab, diasEvaluados);

            detalle.add(HabitacionOcupacionDTO.builder()
                    .habitacionId(habitacion.getId())
                    .codigo(habitacion.getCodigo())
                    .tipo(habitacion.getTipo())
                    .estado(habitacion.getEstado())
                    .cantidadReservas(reservasHab.size())
                    .nochesOcupadas(nochesOcupadasHab)
                    .porcentajeOcupacion(porcentajeHab)
                    .build());
        }

        int totalHabitaciones = habitaciones.size();
        int fueraDeServicio = totalHabitaciones - operativas;
        long nochesDisponibles = operativas * diasEvaluados;
        BigDecimal porcentajeGlobal = calcularPorcentaje(totalNochesOcupadas, nochesDisponibles);

        return OcupacionReporteDTO.builder()
                .desde(desde)
                .hasta(hasta)
                .diasEvaluados(diasEvaluados)
                .totalHabitaciones(totalHabitaciones)
                .habitacionesOperativas(operativas)
                .habitacionesFueraDeServicio(fueraDeServicio)
                .habitacionesConReservas(conReservas)
                .nochesDisponibles(nochesDisponibles)
                .nochesOcupadas(totalNochesOcupadas)
                .porcentajeOcupacion(porcentajeGlobal)
                .detalleHabitaciones(detalle)
                .build();
    }

    private void validarRangoOpcional(LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw new BusinessException("La fecha 'hasta' no puede ser anterior a la fecha 'desde'");
        }
    }

    private AsientoLibroDiarioDTO toAsientoDTO(AsientoContable asiento) {
        List<LineaLibroDiarioDTO> lineasDTO = asiento.getLineas().stream()
                .sorted(Comparator.comparing(LineaAsiento::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toLineaDTO)
                .toList();

        return AsientoLibroDiarioDTO.builder()
                .asientoId(asiento.getId())
                .fecha(asiento.getFecha())
                .glosa(asiento.getGlosa())
                .totalDebe(asiento.totalDebe().setScale(2, RoundingMode.HALF_UP))
                .totalHaber(asiento.totalHaber().setScale(2, RoundingMode.HALF_UP))
                .cuadrado(asiento.estaCuadrado())
                .lineas(lineasDTO)
                .build();
    }

    private LineaLibroDiarioDTO toLineaDTO(LineaAsiento linea) {
        return LineaLibroDiarioDTO.builder()
                .lineaId(linea.getId())
                .cuentaId(linea.getCuenta().getId())
                .cuentaCodigo(linea.getCuenta().getCodigo())
                .cuentaNombre(linea.getCuenta().getNombre())
                .debe(linea.getDebe().setScale(2, RoundingMode.HALF_UP))
                .haber(linea.getHaber().setScale(2, RoundingMode.HALF_UP))
                .build();
    }

    private HuespedReporteDTO toHuespedDTO(ReservaHuesped rh) {
        Reserva reserva = rh.getReserva();
        Habitacion habitacion = reserva.getHabitacion();

        return HuespedReporteDTO.builder()
                .reservaId(reserva.getId())
                .huespedId(rh.getHuesped().getId())
                .tipoDocumento(rh.getHuesped().getTipoDocumento())
                .numeroDocumento(rh.getHuesped().getNumeroDocumento())
                .nombres(rh.getHuesped().getNombres())
                .apellidos(rh.getHuesped().getApellidos())
                .habitacionId(habitacion.getId())
                .habitacionCodigo(habitacion.getCodigo())
                .habitacionTipo(habitacion.getTipo())
                .fechaEntrada(reserva.getFechaEntrada())
                .fechaSalida(reserva.getFechaSalida())
                .estadoReserva(reserva.getEstado())
                .ingresoReal(rh.getIngresoReal())
                .salidaReal(rh.getSalidaReal())
                .build();
    }

    private long calcularNochesOcupadas(List<Reserva> reservas, LocalDate desde, LocalDate finExclusivo) {
        if (reservas.isEmpty()) {
            return 0;
        }

        List<LocalDate[]> intervalos = new ArrayList<>();
        for (Reserva reserva : reservas) {
            LocalDate inicio = reserva.getFechaEntrada().isAfter(desde) ? reserva.getFechaEntrada() : desde;
            LocalDate fin = reserva.getFechaSalida().isBefore(finExclusivo) ? reserva.getFechaSalida() : finExclusivo;
            if (fin.isAfter(inicio)) {
                intervalos.add(new LocalDate[]{inicio, fin});
            }
        }

        if (intervalos.isEmpty()) {
            return 0;
        }

        intervalos.sort(Comparator.comparing(intervalo -> intervalo[0]));

        long noches = 0;
        LocalDate actualInicio = intervalos.get(0)[0];
        LocalDate actualFin = intervalos.get(0)[1];

        for (int i = 1; i < intervalos.size(); i++) {
            LocalDate siguienteInicio = intervalos.get(i)[0];
            LocalDate siguienteFin = intervalos.get(i)[1];

            if (!siguienteInicio.isAfter(actualFin)) {
                if (siguienteFin.isAfter(actualFin)) {
                    actualFin = siguienteFin;
                }
            } else {
                noches += ChronoUnit.DAYS.between(actualInicio, actualFin);
                actualInicio = siguienteInicio;
                actualFin = siguienteFin;
            }
        }
        noches += ChronoUnit.DAYS.between(actualInicio, actualFin);
        return noches;
    }

    private BigDecimal calcularPorcentaje(long numerador, long denominador) {
        if (denominador <= 0 || numerador <= 0) {
            return CERO;
        }
        return BigDecimal.valueOf(numerador)
                .multiply(CIEN)
                .divide(BigDecimal.valueOf(denominador), 2, RoundingMode.HALF_UP);
    }
}