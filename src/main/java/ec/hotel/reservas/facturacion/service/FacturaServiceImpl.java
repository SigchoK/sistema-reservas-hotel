package ec.hotel.reservas.facturacion.service;

import ec.hotel.reservas.clientes.model.Cliente;
import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.configuracion.service.ParametroSistemaService;
import ec.hotel.reservas.facturacion.dto.DetalleFacturaResponse;
import ec.hotel.reservas.facturacion.dto.FacturaDetalleResponse;
import ec.hotel.reservas.facturacion.dto.FacturaRequest;
import ec.hotel.reservas.facturacion.dto.FacturaResponse;
import ec.hotel.reservas.facturacion.model.DetalleFactura;
import ec.hotel.reservas.facturacion.model.EstadoFactura;
import ec.hotel.reservas.facturacion.model.Factura;
import ec.hotel.reservas.facturacion.repository.FacturaRepository;
import ec.hotel.reservas.facturacion.repository.FacturaSpecifications;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.model.Reserva;
import ec.hotel.reservas.habitaciones.repository.ReservaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class FacturaServiceImpl implements FacturaService {

    static final String CLAVE_IVA = "IVA_PORCENTAJE";

    /** Formato establecimiento-punto de emisión-secuencial (ej. 001-001-000000001). */
    private static final String FORMATO_NUMERO = "001-001-%09d";

    private final FacturaRepository facturaRepository;
    private final ReservaRepository reservaRepository;
    private final ParametroSistemaService parametroSistemaService;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public Page<FacturaResponse> listar(EstadoFactura estado, LocalDate desde, LocalDate hasta, Pageable pageable) {
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw new BusinessException("La fecha 'hasta' no puede ser anterior a la fecha 'desde'");
        }
        Specification<Factura> filtro = Specification.unrestricted();
        if (estado != null) {
            filtro = filtro.and(FacturaSpecifications.conEstado(estado));
        }
        if (desde != null) {
            filtro = filtro.and(FacturaSpecifications.emitidaDesde(desde));
        }
        if (hasta != null) {
            filtro = filtro.and(FacturaSpecifications.emitidaHasta(hasta));
        }
        return facturaRepository.findAll(filtro, pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public FacturaDetalleResponse obtenerPorId(Long id) {
        Factura factura = facturaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Factura no encontrada con id: " + id));
        return toDetalle(factura);
    }

    @Override
    @Transactional
    public FacturaDetalleResponse emitir(FacturaRequest request) {
        Long reservaId = request.reservaId();
        Reserva reserva = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada con id: " + reservaId));

        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new BusinessException("No se puede facturar una reserva CANCELADA");
        }
        if (facturaRepository.existsByReservaId(reservaId)) {
            throw new ConflictException("La reserva con id " + reservaId + " ya tiene una factura emitida");
        }

        Factura factura = Factura.builder()
                .reserva(reserva)
                .numero(generarNumero())
                .fechaEmision(LocalDate.now(clock))
                .estado(EstadoFactura.EMITIDA)
                .build();
        factura.agregarDetalle(construirDetalleHospedaje(reserva));
        factura.calcularTotales(obtenerPorcentajeIva());

        return toDetalle(facturaRepository.save(factura));
    }

    private DetalleFactura construirDetalleHospedaje(Reserva reserva) {
        long noches = ChronoUnit.DAYS.between(reserva.getFechaEntrada(), reserva.getFechaSalida());
        if (noches <= 0) {
            throw new BusinessException("La reserva debe tener al menos una noche de estadía para facturarse");
        }
        String descripcion = "Hospedaje habitación " + reserva.getHabitacion().getCodigo()
                + " del " + reserva.getFechaEntrada() + " al " + reserva.getFechaSalida()
                + " (" + noches + (noches == 1 ? " noche)" : " noches)");

        return DetalleFactura.builder()
                .descripcion(descripcion)
                .cantidad(BigDecimal.valueOf(noches))
                .precioUnitario(reserva.getTarifaPactada())
                .build();
    }

    private BigDecimal obtenerPorcentajeIva() {
        String valor = parametroSistemaService.obtenerValor(CLAVE_IVA);
        try {
            BigDecimal porcentaje = new BigDecimal(valor.trim());
            if (porcentaje.signum() < 0) {
                throw new BusinessException("El parámetro " + CLAVE_IVA + " no puede ser negativo");
            }
            return porcentaje;
        } catch (NumberFormatException ex) {
            throw new BusinessException("El parámetro " + CLAVE_IVA + " no tiene un valor numérico válido: " + valor);
        }
    }

    /**
     * Secuencial basado en la cantidad de facturas (no se eliminan facturas).
     * Ante una emisión concurrente, la restricción UNIQUE de numero responde 409.
     */
    private String generarNumero() {
        return String.format(FORMATO_NUMERO, facturaRepository.count() + 1);
    }

    private FacturaResponse toResponse(Factura factura) {
        return new FacturaResponse(
                factura.getId(),
                factura.getNumero(),
                factura.getReserva().getId(),
                factura.getFechaEmision(),
                factura.getSubtotal(),
                factura.getImpuesto(),
                factura.getTotal(),
                factura.getEstado()
        );
    }

    private FacturaDetalleResponse toDetalle(Factura factura) {
        Cliente cliente = factura.getReserva().getCliente();
        return new FacturaDetalleResponse(
                factura.getId(),
                factura.getNumero(),
                factura.getReserva().getId(),
                cliente.getId(),
                cliente.getNombres() + " " + cliente.getApellidos(),
                factura.getFechaEmision(),
                factura.getDetalles().stream()
                        .map(d -> new DetalleFacturaResponse(d.getId(), d.getDescripcion(), d.getCantidad(),
                                d.getPrecioUnitario(), d.calcularSubtotal()))
                        .toList(),
                factura.getSubtotal(),
                factura.getImpuesto(),
                factura.getTotal(),
                factura.totalPagado(),
                factura.calcularSaldo(),
                factura.getEstado()
        );
    }
}
