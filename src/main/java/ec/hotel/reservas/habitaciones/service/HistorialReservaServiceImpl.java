package ec.hotel.reservas.habitaciones.service;

import ec.hotel.reservas.habitaciones.dto.HistorialReservaResponse;
import ec.hotel.reservas.habitaciones.model.AccionReserva;
import ec.hotel.reservas.habitaciones.model.HistorialReserva;
import ec.hotel.reservas.habitaciones.model.Reserva;
import ec.hotel.reservas.habitaciones.repository.HistorialReservaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class HistorialReservaServiceImpl implements HistorialReservaService {

    private final HistorialReservaRepository historialReservaRepository;
    private final UsuarioActualProvider usuarioActualProvider;
    private final Clock clock;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(Reserva reserva, AccionReserva accion, Map<String, Object> detalle) {
        historialReservaRepository.save(HistorialReserva.builder()
                .reserva(reserva)
                .usuario(usuarioActualProvider.obtenerUsuarioActual())
                .accion(accion)
                .detalle(new LinkedHashMap<>(detalle))
                .fechaHora(OffsetDateTime.now(clock))
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<HistorialReservaResponse> listarPorReserva(Long reservaId, Pageable pageable) {
        return historialReservaRepository.findByReservaId(reservaId, pageable)
                .map(h -> new HistorialReservaResponse(
                        h.getId(),
                        reservaId,
                        h.getUsuario().getId(),
                        h.getUsuario().getNombreUsuario(),
                        h.getAccion(),
                        h.getDetalle(),
                        h.getFechaHora()
                ));
    }
}
