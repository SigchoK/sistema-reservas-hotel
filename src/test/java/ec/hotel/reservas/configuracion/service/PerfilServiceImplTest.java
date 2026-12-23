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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PerfilServiceImplTest {

    @Mock
    private PerfilRepository perfilRepository;

    @Mock
    private PermisoRepository permisoRepository;

    @InjectMocks
    private PerfilServiceImpl perfilService;

    private static Perfil perfilEjemplo() {
        return Perfil.builder()
                .id(1L)
                .nombre("RECEPCION")
                .permisos(new HashSet<>(Set.of(
                        Permiso.builder().id(2L).codigo("RESERVA_CONSULTAR").build(),
                        Permiso.builder().id(1L).codigo("CLIENTE_CONSULTAR").build()
                )))
                .build();
    }

    @Test
    @DisplayName("listar devuelve perfiles paginados con códigos de permisos ordenados alfabéticamente")
    void listarPerfiles() {
        Pageable pageable = PageRequest.of(0, 10);
        when(perfilRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(perfilEjemplo())));

        Page<PerfilResponse> page = perfilService.listar(pageable);

        assertThat(page.getTotalElements()).isEqualTo(1);
        PerfilResponse resp = page.getContent().get(0);
        assertThat(resp.nombre()).isEqualTo("RECEPCION");
        assertThat(resp.permisos()).containsExactly("CLIENTE_CONSULTAR", "RESERVA_CONSULTAR");
    }

    @Test
    @DisplayName("obtenerPorId devuelve el perfil cuando existe y lanza 404 si no existe")
    void obtenerPorId() {
        when(perfilRepository.findWithPermisosById(1L)).thenReturn(Optional.of(perfilEjemplo()));
        PerfilResponse resp = perfilService.obtenerPorId(1L);
        assertThat(resp.id()).isEqualTo(1L);
        assertThat(resp.nombre()).isEqualTo("RECEPCION");

        when(perfilRepository.findWithPermisosById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> perfilService.obtenerPorId(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("crear recorta el nombre y guarda el nuevo perfil")
    void crearPerfilExitoso() {
        when(perfilRepository.existsByNombreIgnoreCase("AUDITOR")).thenReturn(false);
        when(perfilRepository.save(any(Perfil.class))).thenAnswer(inv -> {
            Perfil p = inv.getArgument(0);
            p.setId(4L);
            return p;
        });

        PerfilResponse resp = perfilService.crear(new PerfilRequest("  AUDITOR  "));

        assertThat(resp.id()).isEqualTo(4L);
        assertThat(resp.nombre()).isEqualTo("AUDITOR");
        assertThat(resp.permisos()).isEmpty();
    }

    @Test
    @DisplayName("crear lanza ConflictException si ya existe un perfil con ese nombre")
    void crearPerfilDuplicado() {
        when(perfilRepository.existsByNombreIgnoreCase("ADMIN")).thenReturn(true);

        assertThatThrownBy(() -> perfilService.crear(new PerfilRequest("ADMIN")))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("ADMIN");
        verify(perfilRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizar renombra el perfil si no hay duplicado y valida 404/409")
    void actualizarPerfil() {
        Perfil existente = perfilEjemplo();
        when(perfilRepository.findWithPermisosById(1L)).thenReturn(Optional.of(existente));
        when(perfilRepository.existsByNombreIgnoreCaseAndIdNot("RECEPCION_SENIOR", 1L)).thenReturn(false);
        when(perfilRepository.save(existente)).thenReturn(existente);

        PerfilResponse resp = perfilService.actualizar(1L, new PerfilRequest(" RECEPCION_SENIOR "));
        assertThat(resp.nombre()).isEqualTo("RECEPCION_SENIOR");

        when(perfilRepository.existsByNombreIgnoreCaseAndIdNot("ADMIN", 1L)).thenReturn(true);
        assertThatThrownBy(() -> perfilService.actualizar(1L, new PerfilRequest("ADMIN")))
                .isInstanceOf(ConflictException.class);

        when(perfilRepository.findWithPermisosById(88L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> perfilService.actualizar(88L, new PerfilRequest("OTRO")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("asignarPermisos normaliza códigos a mayúsculas y reemplaza el conjunto del perfil")
    void asignarPermisosExitoso() {
        Perfil existente = perfilEjemplo();
        Permiso p1 = Permiso.builder().id(10L).codigo("REPORTE_CONSULTAR").build();
        Permiso p2 = Permiso.builder().id(11L).codigo("FINANZA_CONSULTAR").build();

        when(perfilRepository.findWithPermisosById(1L)).thenReturn(Optional.of(existente));
        when(permisoRepository.findByCodigoIn(Set.of("REPORTE_CONSULTAR", "FINANZA_CONSULTAR")))
                .thenReturn(List.of(p1, p2));
        when(perfilRepository.save(existente)).thenReturn(existente);

        PerfilResponse resp = perfilService.asignarPermisos(
                1L, new AsignarPermisosRequest(List.of("  reporte_consultar ", "FINANZA_CONSULTAR")));

        assertThat(resp.permisos()).containsExactly("FINANZA_CONSULTAR", "REPORTE_CONSULTAR");
        verify(perfilRepository).save(existente);
    }

    @Test
    @DisplayName("asignarPermisos lanza ResourceNotFoundException listando los códigos inexistentes")
    void asignarPermisosConCodigosInexistentes() {
        Perfil existente = perfilEjemplo();
        Permiso p1 = Permiso.builder().id(10L).codigo("REPORTE_CONSULTAR").build();

        when(perfilRepository.findWithPermisosById(1L)).thenReturn(Optional.of(existente));
        when(permisoRepository.findByCodigoIn(Set.of("REPORTE_CONSULTAR", "PERMISO_FALSO")))
                .thenReturn(List.of(p1));

        assertThatThrownBy(() -> perfilService.asignarPermisos(
                1L, new AsignarPermisosRequest(List.of("REPORTE_CONSULTAR", "permiso_falso"))))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("PERMISO_FALSO");
        verify(perfilRepository, never()).save(any());
    }

    @Test
    @DisplayName("asignarPermisos lanza ResourceNotFoundException si el perfil no existe")
    void asignarPermisosPerfilNoEncontrado() {
        when(perfilRepository.findWithPermisosById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> perfilService.asignarPermisos(
                99L, new AsignarPermisosRequest(List.of("REPORTE_CONSULTAR"))))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }
}