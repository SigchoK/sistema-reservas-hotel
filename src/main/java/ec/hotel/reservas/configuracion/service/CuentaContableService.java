package ec.hotel.reservas.configuracion.service;

import ec.hotel.reservas.configuracion.dto.CuentaContableRequest;
import ec.hotel.reservas.configuracion.dto.CuentaContableResponse;
import ec.hotel.reservas.configuracion.model.TipoCuenta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CuentaContableService {

    Page<CuentaContableResponse> listar(TipoCuenta tipo, Boolean activa, Pageable pageable);

    CuentaContableResponse obtenerPorId(Long id);

    CuentaContableResponse crear(CuentaContableRequest request);

    CuentaContableResponse actualizar(Long id, CuentaContableRequest request);
}