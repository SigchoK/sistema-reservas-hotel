package ec.hotel.reservas.configuracion.dto;

import ec.hotel.reservas.configuracion.model.TipoCuenta;

public record CuentaContableResponse(
        Long id,
        String codigo,
        String nombre,
        TipoCuenta tipo,
        Long cuentaPadreId,
        String cuentaPadreCodigo,
        Boolean activa
) {
}