package ec.hotel.reservas.configuracion.service;

import ec.hotel.reservas.configuracion.dto.AsignarPermisosRequest;
import ec.hotel.reservas.configuracion.dto.PerfilRequest;
import ec.hotel.reservas.configuracion.dto.PerfilResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PerfilService {

    Page<PerfilResponse> listar(Pageable pageable);

    PerfilResponse obtenerPorId(Long id);

    PerfilResponse crear(PerfilRequest request);

    PerfilResponse actualizar(Long id, PerfilRequest request);

    PerfilResponse asignarPermisos(Long id, AsignarPermisosRequest request);
}