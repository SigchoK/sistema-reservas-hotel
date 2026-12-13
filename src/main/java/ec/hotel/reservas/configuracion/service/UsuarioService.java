package ec.hotel.reservas.configuracion.service;

import ec.hotel.reservas.configuracion.dto.UsuarioCreateRequest;
import ec.hotel.reservas.configuracion.dto.UsuarioResponse;
import ec.hotel.reservas.configuracion.dto.UsuarioUpdateRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UsuarioService {

    Page<UsuarioResponse> listar(Pageable pageable);

    UsuarioResponse obtenerPorId(Long id);

    UsuarioResponse crear(UsuarioCreateRequest request);

    UsuarioResponse actualizar(Long id, UsuarioUpdateRequest request);

    UsuarioResponse desactivar(Long id);
}