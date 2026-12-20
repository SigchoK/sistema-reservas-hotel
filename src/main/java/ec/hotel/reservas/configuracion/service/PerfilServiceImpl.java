package ec.hotel.reservas.configuracion.service;

import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.configuracion.dto.AsignarPermisosRequest;
import ec.hotel.reservas.configuracion.dto.PerfilRequest;
import ec.hotel.reservas.configuracion.dto.PerfilResponse;
import ec.hotel.reservas.configuracion.model.Perfil;
import ec.hotel.reservas.configuracion.model.Permiso;
import ec.hotel.reservas.configuracion.repository.PerfilRepository;
import ec.hotel.reservas.configuracion.repository.PermisoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PerfilServiceImpl implements PerfilService {

    private final PerfilRepository perfilRepository;
    private final PermisoRepository permisoRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<PerfilResponse> listar(Pageable pageable) {
        return perfilRepository.findAll(pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public PerfilResponse obtenerPorId(Long id) {
        Perfil perfil = perfilRepository.findWithPermisosById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado con id: " + id));
        return toResponse(perfil);
    }

    @Override
    @Transactional
    public PerfilResponse crear(PerfilRequest request) {
        String nombre = request.nombre().trim();
        if (perfilRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictException("Ya existe un perfil con nombre: " + nombre);
        }

        Perfil perfil = Perfil.builder()
                .nombre(nombre)
                .build();

        return toResponse(perfilRepository.save(perfil));
    }

    @Override
    @Transactional
    public PerfilResponse actualizar(Long id, PerfilRequest request) {
        Perfil perfil = perfilRepository.findWithPermisosById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado con id: " + id));

        String nombre = request.nombre().trim();
        if (perfilRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ConflictException("Ya existe otro perfil con nombre: " + nombre);
        }

        perfil.setNombre(nombre);
        return toResponse(perfilRepository.save(perfil));
    }

    @Override
    @Transactional
    public PerfilResponse asignarPermisos(Long id, AsignarPermisosRequest request) {
        Perfil perfil = perfilRepository.findWithPermisosById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado con id: " + id));

        Set<String> codigosSolicitados = request.permisos().stream()
                .map(codigo -> codigo.trim().toUpperCase())
                .collect(Collectors.toSet());

        List<Permiso> permisosEncontrados = permisoRepository.findByCodigoIn(codigosSolicitados);
        Set<String> codigosEncontrados = permisosEncontrados.stream()
                .map(Permiso::getCodigo)
                .collect(Collectors.toSet());

        List<String> faltantes = codigosSolicitados.stream()
                .filter(codigo -> !codigosEncontrados.contains(codigo))
                .sorted()
                .toList();

        if (!faltantes.isEmpty()) {
            throw new ResourceNotFoundException("Permisos no encontrados: " + String.join(", ", faltantes));
        }

        perfil.setPermisos(new HashSet<>(permisosEncontrados));
        return toResponse(perfilRepository.save(perfil));
    }

    private PerfilResponse toResponse(Perfil perfil) {
        List<String> codigosPermisos = perfil.getPermisos().stream()
                .map(Permiso::getCodigo)
                .sorted()
                .toList();

        return new PerfilResponse(perfil.getId(), perfil.getNombre(), codigosPermisos);
    }
}