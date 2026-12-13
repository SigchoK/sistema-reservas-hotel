package ec.hotel.reservas.configuracion.service;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.configuracion.dto.CuentaContableRequest;
import ec.hotel.reservas.configuracion.dto.CuentaContableResponse;
import ec.hotel.reservas.configuracion.model.CuentaContable;
import ec.hotel.reservas.configuracion.model.TipoCuenta;
import ec.hotel.reservas.configuracion.repository.CuentaContableRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CuentaContableServiceImpl implements CuentaContableService {

    private final CuentaContableRepository cuentaContableRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<CuentaContableResponse> listar(TipoCuenta tipo, Boolean activa, Pageable pageable) {
        Page<CuentaContable> pagina;
        if (tipo != null && activa != null) {
            pagina = cuentaContableRepository.findByTipoAndActiva(tipo, activa, pageable);
        } else if (tipo != null) {
            pagina = cuentaContableRepository.findByTipo(tipo, pageable);
        } else if (activa != null) {
            pagina = cuentaContableRepository.findByActiva(activa, pageable);
        } else {
            pagina = cuentaContableRepository.findAll(pageable);
        }
        return pagina.map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public CuentaContableResponse obtenerPorId(Long id) {
        CuentaContable cuenta = cuentaContableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cuenta contable no encontrada con id: " + id));
        return toResponse(cuenta);
    }

    @Override
    @Transactional
    public CuentaContableResponse crear(CuentaContableRequest request) {
        String codigo = request.codigo().trim();
        if (cuentaContableRepository.existsByCodigo(codigo)) {
            throw new ConflictException("Ya existe una cuenta contable con código: " + codigo);
        }

        CuentaContable cuentaPadre = resolverCuentaPadre(request.cuentaPadreId(), null);

        CuentaContable cuenta = CuentaContable.builder()
                .codigo(codigo)
                .nombre(request.nombre().trim())
                .tipo(request.tipo())
                .cuentaPadre(cuentaPadre)
                .activa(request.activa() != null ? request.activa() : true)
                .build();

        return toResponse(cuentaContableRepository.save(cuenta));
    }

    @Override
    @Transactional
    public CuentaContableResponse actualizar(Long id, CuentaContableRequest request) {
        CuentaContable cuenta = cuentaContableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cuenta contable no encontrada con id: " + id));

        String codigo = request.codigo().trim();
        if (cuentaContableRepository.existsByCodigoAndIdNot(codigo, id)) {
            throw new ConflictException("Ya existe otra cuenta contable con código: " + codigo);
        }

        CuentaContable cuentaPadre = resolverCuentaPadre(request.cuentaPadreId(), id);

        cuenta.setCodigo(codigo);
        cuenta.setNombre(request.nombre().trim());
        cuenta.setTipo(request.tipo());
        cuenta.setCuentaPadre(cuentaPadre);
        if (request.activa() != null) {
            cuenta.setActiva(request.activa());
        }

        return toResponse(cuentaContableRepository.save(cuenta));
    }

    private CuentaContable resolverCuentaPadre(Long cuentaPadreId, Long cuentaActualId) {
        if (cuentaPadreId == null) {
            return null;
        }
        if (cuentaActualId != null && cuentaPadreId.equals(cuentaActualId)) {
            throw new BusinessException("Una cuenta contable no puede ser padre de sí misma.");
        }

        CuentaContable padre = cuentaContableRepository.findById(cuentaPadreId)
                .orElseThrow(() -> new ResourceNotFoundException("Cuenta contable padre no encontrada con id: " + cuentaPadreId));

        if (cuentaActualId != null) {
            CuentaContable cursor = padre.getCuentaPadre();
            while (cursor != null) {
                if (cuentaActualId.equals(cursor.getId())) {
                    throw new BusinessException("La cuenta padre seleccionada genera una referencia circular.");
                }
                cursor = cursor.getCuentaPadre();
            }
        }
        return padre;
    }

    private CuentaContableResponse toResponse(CuentaContable cuenta) {
        Long padreId = cuenta.getCuentaPadre() != null ? cuenta.getCuentaPadre().getId() : null;
        String padreCodigo = cuenta.getCuentaPadre() != null ? cuenta.getCuentaPadre().getCodigo() : null;

        return new CuentaContableResponse(
                cuenta.getId(),
                cuenta.getCodigo(),
                cuenta.getNombre(),
                cuenta.getTipo(),
                padreId,
                padreCodigo,
                cuenta.getActiva()
        );
    }
}