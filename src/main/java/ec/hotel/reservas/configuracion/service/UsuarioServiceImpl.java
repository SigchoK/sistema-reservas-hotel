package ec.hotel.reservas.configuracion.service;

import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.configuracion.dto.UsuarioCreateRequest;
import ec.hotel.reservas.configuracion.dto.UsuarioResponse;
import ec.hotel.reservas.configuracion.dto.UsuarioUpdateRequest;
import ec.hotel.reservas.configuracion.model.Perfil;
import ec.hotel.reservas.configuracion.model.Usuario;
import ec.hotel.reservas.configuracion.repository.PerfilRepository;
import ec.hotel.reservas.configuracion.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public Page<UsuarioResponse> listar(Pageable pageable) {
        return usuarioRepository.findAll(pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public UsuarioResponse obtenerPorId(Long id) {
        Usuario usuario = usuarioRepository.findWithPerfilById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + id));
        return toResponse(usuario);
    }

    @Override
    @Transactional
    public UsuarioResponse crear(UsuarioCreateRequest request) {
        String nombreUsuario = request.nombreUsuario().trim();
        if (usuarioRepository.existsByNombreUsuario(nombreUsuario)) {
            throw new ConflictException("Ya existe un usuario con nombreUsuario: " + nombreUsuario);
        }

        Perfil perfil = perfilRepository.findById(request.perfilId())
                .orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado con id: " + request.perfilId()));

        Usuario usuario = Usuario.builder()
                .perfil(perfil)
                .nombres(request.nombres().trim())
                .apellidos(request.apellidos().trim())
                .nombreUsuario(nombreUsuario)
                .passwordHash(passwordEncoder.encode(request.password()))
                .activo(true)
                .build();

        return toResponse(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioUpdateRequest request) {
        Usuario usuario = usuarioRepository.findWithPerfilById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + id));

        String nombreUsuario = request.nombreUsuario().trim();
        if (usuarioRepository.existsByNombreUsuarioAndIdNot(nombreUsuario, id)) {
            throw new ConflictException("Ya existe otro usuario con nombreUsuario: " + nombreUsuario);
        }

        Perfil perfil = perfilRepository.findById(request.perfilId())
                .orElseThrow(() -> new ResourceNotFoundException("Perfil no encontrado con id: " + request.perfilId()));

        usuario.setPerfil(perfil);
        usuario.setNombres(request.nombres().trim());
        usuario.setApellidos(request.apellidos().trim());
        usuario.setNombreUsuario(nombreUsuario);

        if (request.password() != null && !request.password().isBlank()) {
            usuario.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        if (request.activo() != null) {
            usuario.setActivo(request.activo());
        }

        return toResponse(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public UsuarioResponse desactivar(Long id) {
        Usuario usuario = usuarioRepository.findWithPerfilById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + id));

        usuario.desactivar();
        return toResponse(usuarioRepository.save(usuario));
    }

    private UsuarioResponse toResponse(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getPerfil().getId(),
                usuario.getPerfil().getNombre(),
                usuario.getNombres(),
                usuario.getApellidos(),
                usuario.getNombreUsuario(),
                usuario.getActivo()
        );
    }
}