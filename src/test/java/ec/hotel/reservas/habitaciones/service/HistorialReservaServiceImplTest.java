package ec.hotel.reservas.habitaciones.service;

import ec.hotel.reservas.configuracion.model.Usuario;
import ec.hotel.reservas.habitaciones.dto.HistorialReservaResponse;
import ec.hotel.reservas.habitaciones.model.AccionReserva;
import ec.hotel.reservas.habitaciones.model.HistorialReserva;
import ec.hotel.reservas.habitaciones.model.Reserva;
import ec.hotel.reservas.habitaciones.repository.HistorialReservaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistorialReservaServiceImplTest {

    @Mock
    private HistorialReservaRepository historialRepository;

    @Mock
    private UsuarioActualProvider usuarioActualProvider;

    private Clock clock;
    private HistorialReservaServiceImpl historialService;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(Instant.parse("2026-12-20T15:30:00Z"), ZoneOffset.UTC);
        historialService = new HistorialReservaServiceImpl(historialRepository, usuarioActualProvider, clock);
    }

    @Test
    @DisplayName("registrar persiste la acción con el usuario actual, fecha del reloj y copia del detalle")
    void registrarHistorialExitoso() {
        Usuario usuario = Usuario.builder().id(1L).nombreUsuario("admin").build();
        Reserva reserva = Reserva.builder().id(20L).build();
        when(usuarioActualProvider.obtenerUsuarioActual()).thenReturn(usuario);

        historialService.registrar(reserva, AccionReserva.CONFIRMACION, Map.of("estado", "CONFIRMADA"));

        ArgumentCaptor<HistorialReserva> captor = ArgumentCaptor.forClass(HistorialReserva.class);
        verify(historialRepository).save(captor.capture());
        HistorialReserva guardado = captor.getValue();

        assertThat(guardado.getReserva()).isEqualTo(reserva);
        assertThat(guardado.getUsuario()).isEqualTo(usuario);
        assertThat(guardado.getAccion()).isEqualTo(AccionReserva.CONFIRMACION);
        assertThat(guardado.getDetalle()).containsEntry("estado", "CONFIRMADA");
        assertThat(guardado.getFechaHora()).isEqualTo(OffsetDateTime.of(2026, 12, 20, 15, 30, 0, 0, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("listarPorReserva mapea las entradas del historial a HistorialReservaResponse")
    void listarPorReservaMapeaDtos() {
        Pageable pageable = PageRequest.of(0, 10);
        Usuario usuario = Usuario.builder().id(2L).nombreUsuario("recepcion").build();
        OffsetDateTime fecha = OffsetDateTime.of(2026, 12, 20, 15, 30, 0, 0, ZoneOffset.UTC);
        HistorialReserva entrada = HistorialReserva.builder()
                .id(5L)
                .usuario(usuario)
                .accion(AccionReserva.ENTRADA)
                .detalle(Map.of("huespedes", 2))
                .fechaHora(fecha)
                .build();

        when(historialRepository.findByReservaId(20L, pageable)).thenReturn(new PageImpl<>(List.of(entrada)));

        Page<HistorialReservaResponse> pagina = historialService.listarPorReserva(20L, pageable);

        assertThat(pagina.getTotalElements()).isEqualTo(1);
        HistorialReservaResponse dto = pagina.getContent().get(0);
        assertThat(dto.id()).isEqualTo(5L);
        assertThat(dto.reservaId()).isEqualTo(20L);
        assertThat(dto.usuarioId()).isEqualTo(2L);
        assertThat(dto.nombreUsuario()).isEqualTo("recepcion");
        assertThat(dto.accion()).isEqualTo(AccionReserva.ENTRADA);
        assertThat(dto.detalle()).containsEntry("huespedes", 2);
        assertThat(dto.fechaHora()).isEqualTo(fecha);
    }
}
