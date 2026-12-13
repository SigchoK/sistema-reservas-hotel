package ec.hotel.reservas.configuracion.service;

import ec.hotel.reservas.configuracion.dto.ParametroResponse;
import ec.hotel.reservas.configuracion.dto.ParametroUpdateRequest;

import java.util.List;

public interface ParametroSistemaService {

    List<ParametroResponse> listar();

    ParametroResponse obtenerPorClave(String clave);

    ParametroResponse actualizar(String clave, ParametroUpdateRequest request);

    String obtenerValor(String clave);
}