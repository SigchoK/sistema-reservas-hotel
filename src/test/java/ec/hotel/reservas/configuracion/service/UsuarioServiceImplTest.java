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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceImplTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PerfilRepository perfilRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioServiceImpl usuarioService;

    private static Perfil perfilRecepcion() {
        return Perfil.builder().id(2L).nombre("RECEPCION").build();
    }

    private static Usuario usuarioBase() {
        return Usuario.builder()
                .id(10L)
                .perfil(perfilRecepcion())
                .nombres("Ana")
                .apellidos("Gómez")
                .nombreUsuario("agomez")
                .passwordHash("$2a$10$hashOriginal")
                .activo(true)
                .build();
    }

    @Test
    @DisplayName("listar devuelve página de UsuarioResponse con perfil y estado")
    void listarUsuariosPaginados() {
        Pageable pageable = PageRequest.of(0, 10);
        when(usuarioRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(usuarioBase())));

        Page<UsuarioResponse> resultado = usuarioService.listar(pageable);

        assertThat(resultado.getTotalElements()).isEqualTo(1);
        UsuarioResponse dto = resultado.getContent().get(0);
        assertThat(dto.id()).isEqualTo(10L);
        assertThat(dto.perfilId()).isEqualTo(2L);
        assertThat(dto.perfilNombre()).isEqualTo("RECEPCION");
        assertThat(dto.nombreUsuario()).isEqualTo("agomez");
        assertThat(dto.activo()).isTrue();
    }

    @Test
    @DisplayName("obtenerPorId devuelve el usuario mapeado cuando existe")
    void obtenerPorIdExitoso() {
        when(usuarioRepository.findWithPerfilById(10L)).thenReturn(Optional.of(usuarioBase()));

        UsuarioResponse resp = usuarioService.obtenerPorId(10L);

        assertThat(resp.id()).isEqualTo(10L);
        assertThat(resp.nombres()).isEqualTo("Ana");
        assertThat(resp.apellidos()).isEqualTo("Gómez");
    }

    @Test
    @DisplayName("obtenerPorId lanza ResourceNotFoundException cuando el ID no existe")
    void obtenerPorIdNoEncontrado() {
        when(usuarioRepository.findWithPerfilById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> usuarioService.obtenerPorId(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("crear recorta espacios, cifra contraseña con BCrypt y guarda el usuario activo")
    void crearUsuarioExitoso() {
        UsuarioCreateRequest req = new UsuarioCreateRequest(
                2L, "  Luis  ", "  Pérez  ", "  lperez  ", "ClaveSegura123");
        when(usuarioRepository.existsByNombreUsuario("lperez")).thenReturn(false);
        when(perfilRepository.findById(2L)).thenReturn(Optional.of(perfilRecepcion()));
        when(passwordEncoder.encode("ClaveSegura123")).thenReturn("$2a$10$hashCifrado");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(15L);
            return u;
        });

        UsuarioResponse resp = usuarioService.crear(req);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario guardado = captor.getValue();

        assertThat(guardado.getNombres()).isEqualTo("Luis");
        assertThat(guardado.getApellidos()).isEqualTo("Pérez");
        assertThat(guardado.getNombreUsuario()).isEqualTo("lperez");
        assertThat(guardado.getPasswordHash()).isEqualTo("$2a$10$hashCifrado");
        assertThat(guardado.getActivo()).isTrue();
        assertThat(resp.id()).isEqualTo(15L);
        assertThat(resp.perfilNombre()).isEqualTo("RECEPCION");
    }

    @Test
    @DisplayName("crear lanza ConflictException si el nombreUsuario ya existe")
    void crearRechazaNombreUsuarioDuplicado() {
        UsuarioCreateRequest req = new UsuarioCreateRequest(2L, "Ana", "Gómez", "agomez", "Clave1234");
        when(usuarioRepository.existsByNombreUsuario("agomez")).thenReturn(true);

        assertThatThrownBy(() -> usuarioService.crear(req))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("agomez");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("crear lanza ResourceNotFoundException si el perfilId no existe")
    void crearRechazaPerfilInexistente() {
        UsuarioCreateRequest req = new UsuarioCreateRequest(99L, "Ana", "Gómez", "nueva", "Clave1234");
        when(usuarioRepository.existsByNombreUsuario("nueva")).thenReturn(false);
        when(perfilRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> usuarioService.crear(req))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizar modifica datos, cifra nueva contraseña y actualiza estado activo")
    void actualizarConNuevaContrasenaYEstado() {
        Usuario existente = usuarioBase();
        Perfil nuevoPerfil = Perfil.builder().id(1L).nombre("ADMIN").build();
        UsuarioUpdateRequest req = new UsuarioUpdateRequest(
                1L, " Ana María ", " Gómez Ruiz ", " amgomez ", "NuevaClave999", false);

        when(usuarioRepository.findWithPerfilById(10L)).thenReturn(Optional.of(existente));
        when(usuarioRepository.existsByNombreUsuarioAndIdNot("amgomez", 10L)).thenReturn(false);
        when(perfilRepository.findById(1L)).thenReturn(Optional.of(nuevoPerfil));
        when(passwordEncoder.encode("NuevaClave999")).thenReturn("$2a$10$nuevoHash");
        when(usuarioRepository.save(existente)).thenReturn(existente);

        UsuarioResponse resp = usuarioService.actualizar(10L, req);

        assertThat(existente.getPasswordHash()).isEqualTo("$2a$10$nuevoHash");
        assertThat(resp.perfilNombre()).isEqualTo("ADMIN");
        assertThat(resp.nombres()).isEqualTo("Ana María");
        assertThat(resp.apellidos()).isEqualTo("Gómez Ruiz");
        assertThat(resp.nombreUsuario()).isEqualTo("amgomez");
        assertThat(resp.activo()).isFalse();
    }

    @Test
    @DisplayName("actualizar conserva hash y estado cuando password y activo vienen nulos o vacíos")
    void actualizarSinCambiarContrasenaNiEstado() {
        Usuario existente = usuarioBase();
        UsuarioUpdateRequest req = new UsuarioUpdateRequest(
                2L, "Ana", "Gómez", "agomez", "   ", null);

        when(usuarioRepository.findWithPerfilById(10L)).thenReturn(Optional.of(existente));
        when(usuarioRepository.existsByNombreUsuarioAndIdNot("agomez", 10L)).thenReturn(false);
        when(perfilRepository.findById(2L)).thenReturn(Optional.of(perfilRecepcion()));
        when(usuarioRepository.save(existente)).thenReturn(existente);

        UsuarioResponse resp = usuarioService.actualizar(10L, req);

        assertThat(existente.getPasswordHash()).isEqualTo("$2a$10$hashOriginal");
        assertThat(resp.activo()).isTrue();
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    @DisplayName("actualizar lanza ConflictException si otro usuario usa el mismo nombreUsuario")
    void actualizarRechazaNombreDuplicado() {
        UsuarioUpdateRequest req = new UsuarioUpdateRequest(2L, "Ana", "Gómez", "admin", null, true);
        when(usuarioRepository.findWithPerfilById(10L)).thenReturn(Optional.of(usuarioBase()));
        when(usuarioRepository.existsByNombreUsuarioAndIdNot("admin", 10L)).thenReturn(true);

        assertThatThrownBy(() -> usuarioService.actualizar(10L, req))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("admin");
    }

    @Test
    @DisplayName("actualizar lanza ResourceNotFoundException si el usuario o el perfil no existen")
    void actualizarLanzaNotFoundSiNoExisteUsuarioOPerfil() {
        UsuarioUpdateRequest req = new UsuarioUpdateRequest(77L, "Ana", "Gómez", "agomez", null, true);
        when(usuarioRepository.findWithPerfilById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> usuarioService.actualizar(99L, req))
                .isInstanceOf(ResourceNotFoundException.class);

        when(usuarioRepository.findWithPerfilById(10L)).thenReturn(Optional.of(usuarioBase()));
        when(usuarioRepository.existsByNombreUsuarioAndIdNot("agomez", 10L)).thenReturn(false);
        when(perfilRepository.findById(77L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> usuarioService.actualizar(10L, req))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("77");
    }

    @Test
    @DisplayName("desactivar cambia activo a false y persiste el usuario")
    void desactivarExitoso() {
        Usuario existente = usuarioBase();
        when(usuarioRepository.findWithPerfilById(10L)).thenReturn(Optional.of(existente));
        when(usuarioRepository.save(existente)).thenReturn(existente);

        UsuarioResponse resp = usuarioService.desactivar(10L);

        assertThat(existente.getActivo()).isFalse();
        assertThat(resp.activo()).isFalse();
        verify(usuarioRepository).save(existente);
    }

    @Test
    @DisplayName("desactivar lanza ResourceNotFoundException si el usuario no existe")
    void desactivarNoEncontrado() {
        when(usuarioRepository.findWithPerfilById(50L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> usuarioService.desactivar(50L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("50");
    }
}
