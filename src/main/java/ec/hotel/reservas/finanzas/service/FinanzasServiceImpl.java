package ec.hotel.reservas.finanzas.service;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.configuracion.model.CuentaContable;
import ec.hotel.reservas.configuracion.model.TipoCuenta;
import ec.hotel.reservas.configuracion.repository.CuentaContableRepository;
import ec.hotel.reservas.finanzas.dto.EgresoRequest;
import ec.hotel.reservas.finanzas.dto.EgresoResponse;
import ec.hotel.reservas.finanzas.dto.IngresoResponse;
import ec.hotel.reservas.finanzas.model.AsientoContable;
import ec.hotel.reservas.finanzas.model.Egreso;
import ec.hotel.reservas.finanzas.model.Ingreso;
import ec.hotel.reservas.finanzas.model.LineaAsiento;
import ec.hotel.reservas.finanzas.repository.AsientoContableRepository;
import ec.hotel.reservas.finanzas.repository.EgresoRepository;
import ec.hotel.reservas.finanzas.repository.IngresoRepository;
import ec.hotel.reservas.finanzas.repository.MovimientoSpecifications;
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
public class FinanzasServiceImpl implements FinanzasService {

    /** Cuenta de Caja del plan de cuentas inicial: contrapartida (haber) de todo egreso. */
    static final String CODIGO_CUENTA_CAJA = "1.1.01";

    /** Cuenta de Ingresos por Hospedaje del plan de cuentas inicial: contrapartida (haber) de todo ingreso. */
    static final String CODIGO_CUENTA_INGRESO_HOSPEDAJE = "4.1.01";

    private static final int LONGITUD_MAXIMA_GLOSA = 250;

    private final IngresoRepository ingresoRepository;
    private final EgresoRepository egresoRepository;
    private final AsientoContableRepository asientoContableRepository;
    private final CuentaContableRepository cuentaContableRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<IngresoResponse> listarIngresos(LocalDate desde, LocalDate hasta, Pageable pageable) {
        return ingresoRepository.findAll(construirFiltroFechas(desde, hasta), pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EgresoResponse> listarEgresos(LocalDate desde, LocalDate hasta, Pageable pageable) {
        return egresoRepository.findAll(construirFiltroFechas(desde, hasta), pageable).map(this::toResponse);
    }

    @Override
    @Transactional
    public EgresoResponse registrarEgreso(EgresoRequest request) {
        validarMonto(request.monto());
        if (request.fecha() == null) {
            throw new BusinessException("La fecha del egreso es obligatoria");
        }

        CuentaContable cuentaGasto = buscarCuentaActiva(request.cuentaId());
        validarTipoCuenta(cuentaGasto, TipoCuenta.GASTO, "El egreso debe registrarse en una cuenta de tipo GASTO");
        CuentaContable cuentaCaja = buscarCuentaActivaPorCodigo(CODIGO_CUENTA_CAJA);

        String concepto = request.concepto().trim();
        AsientoContable asiento = registrarAsiento(request.fecha(), "Egreso: " + concepto,
                cuentaGasto, cuentaCaja, request.monto());

        Egreso egreso = Egreso.builder()
                .cuenta(cuentaGasto)
                .asiento(asiento)
                .concepto(concepto)
                .monto(request.monto())
                .fecha(request.fecha())
                .build();

        return toResponse(egresoRepository.save(egreso));
    }

    @Override
    @Transactional
    public IngresoResponse registrarIngresoPorPago(Long pagoId, BigDecimal monto, Long cuentaId,
                                                   LocalDate fecha, String glosa) {
        if (pagoId == null) {
            throw new BusinessException("El pago que origina el ingreso es obligatorio");
        }
        if (cuentaId == null) {
            throw new BusinessException("La cuenta contable del ingreso es obligatoria");
        }
        if (fecha == null) {
            throw new BusinessException("La fecha del ingreso es obligatoria");
        }
        validarMonto(monto);
        if (ingresoRepository.existsByPagoId(pagoId)) {
            throw new ConflictException("Ya existe un ingreso registrado para el pago con id: " + pagoId);
        }

        CuentaContable cuentaDestino = buscarCuentaActiva(cuentaId);
        validarTipoCuenta(cuentaDestino, TipoCuenta.ACTIVO,
                "El ingreso debe registrarse en una cuenta de tipo ACTIVO (Caja o Bancos)");
        CuentaContable cuentaIngreso = buscarCuentaActivaPorCodigo(CODIGO_CUENTA_INGRESO_HOSPEDAJE);

        AsientoContable asiento = registrarAsiento(fecha, resolverGlosaIngreso(pagoId, glosa),
                cuentaDestino, cuentaIngreso, monto);

        Ingreso ingreso = Ingreso.builder()
                .pagoId(pagoId)
                .cuenta(cuentaDestino)
                .asiento(asiento)
                .monto(monto)
                .fecha(fecha)
                .build();

        return toResponse(ingresoRepository.save(ingreso));
    }

    /**
     * Genera un asiento de partida doble con una línea al debe y otra al haber por el mismo monto.
     * Se ejecuta dentro de la transacción del movimiento que lo origina.
     */
    private AsientoContable registrarAsiento(LocalDate fecha, String glosa, CuentaContable cuentaDebe,
                                             CuentaContable cuentaHaber, BigDecimal monto) {
        AsientoContable asiento = AsientoContable.builder()
                .fecha(fecha)
                .glosa(glosa)
                .build();
        asiento.agregarLinea(LineaAsiento.alDebe(cuentaDebe, monto));
        asiento.agregarLinea(LineaAsiento.alHaber(cuentaHaber, monto));

        if (!asiento.estaCuadrado()) {
            throw new BusinessException("El asiento contable no está cuadrado: el total del debe y del haber difieren");
        }
        return asientoContableRepository.save(asiento);
    }

    private CuentaContable buscarCuentaActiva(Long cuentaId) {
        CuentaContable cuenta = cuentaContableRepository.findById(cuentaId)
                .orElseThrow(() -> new ResourceNotFoundException("Cuenta contable no encontrada con id: " + cuentaId));
        return validarCuentaActiva(cuenta);
    }

    private CuentaContable buscarCuentaActivaPorCodigo(String codigo) {
        CuentaContable cuenta = cuentaContableRepository.findByCodigo(codigo)
                .orElseThrow(() -> new ResourceNotFoundException("Cuenta contable no encontrada con código: " + codigo));
        return validarCuentaActiva(cuenta);
    }

    private CuentaContable validarCuentaActiva(CuentaContable cuenta) {
        if (!Boolean.TRUE.equals(cuenta.getActiva())) {
            throw new BusinessException("La cuenta contable " + cuenta.getCodigo() + " se encuentra inactiva");
        }
        return cuenta;
    }

    private void validarTipoCuenta(CuentaContable cuenta, TipoCuenta tipoEsperado, String mensaje) {
        if (cuenta.getTipo() != tipoEsperado) {
            throw new BusinessException(mensaje);
        }
    }

    /** Defensa de dominio: el servicio puede invocarse sin pasar por la validación del controlador. */
    private void validarMonto(BigDecimal monto) {
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("El monto debe ser mayor a 0");
        }
    }

    private String resolverGlosaIngreso(Long pagoId, String glosa) {
        if (glosa == null || glosa.isBlank()) {
            return "Ingreso por pago #" + pagoId;
        }
        String glosaNormalizada = glosa.trim();
        if (glosaNormalizada.length() > LONGITUD_MAXIMA_GLOSA) {
            throw new BusinessException("La glosa no puede superar los " + LONGITUD_MAXIMA_GLOSA + " caracteres");
        }
        return glosaNormalizada;
    }

    private <T> Specification<T> construirFiltroFechas(LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            throw new BusinessException("La fecha 'hasta' debe ser igual o posterior a la fecha 'desde'");
        }
        Specification<T> filtro = Specification.unrestricted();
        if (desde != null) {
            filtro = filtro.and(MovimientoSpecifications.conFechaDesde(desde));
        }
        if (hasta != null) {
            filtro = filtro.and(MovimientoSpecifications.conFechaHasta(hasta));
        }
        return filtro;
    }

    private IngresoResponse toResponse(Ingreso ingreso) {
        return new IngresoResponse(
                ingreso.getId(),
                ingreso.getPagoId(),
                ingreso.getMonto(),
                ingreso.getFecha(),
                ingreso.getCuenta().getId(),
                ingreso.getCuenta().getCodigo(),
                ingreso.getCuenta().getNombre(),
                ingreso.getAsiento().getId()
        );
    }

    private EgresoResponse toResponse(Egreso egreso) {
        return new EgresoResponse(
                egreso.getId(),
                egreso.getConcepto(),
                egreso.getMonto(),
                egreso.getFecha(),
                egreso.getCuenta().getId(),
                egreso.getCuenta().getCodigo(),
                egreso.getCuenta().getNombre(),
                egreso.getAsiento().getId()
        );
    }
}
