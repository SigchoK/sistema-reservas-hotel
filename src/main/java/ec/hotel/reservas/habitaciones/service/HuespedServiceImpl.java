package ec.hotel.reservas.habitaciones.service;

import ec.hotel.reservas.habitaciones.dto.HuespedRequest;
import ec.hotel.reservas.habitaciones.model.Huesped;
import ec.hotel.reservas.habitaciones.repository.HuespedRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class HuespedServiceImpl implements HuespedService {

    private final HuespedRepository huespedRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<Huesped> buscarPorDocumento(String tipoDocumento, String numeroDocumento) {
        return huespedRepository.findByTipoDocumentoAndNumeroDocumento(
                normalizarTipoDocumento(tipoDocumento),
                normalizarNumeroDocumento(numeroDocumento)
        );
    }

    @Override
    @Transactional
    public Huesped obtenerORegistrar(HuespedRequest request) {
        String tipoDocumento = normalizarTipoDocumento(request.tipoDocumento());
        String numeroDocumento = normalizarNumeroDocumento(request.numeroDocumento());

        return huespedRepository.findByTipoDocumentoAndNumeroDocumento(tipoDocumento, numeroDocumento)
                .orElseGet(() -> huespedRepository.save(Huesped.builder()
                        .tipoDocumento(tipoDocumento)
                        .numeroDocumento(numeroDocumento)
                        .nombres(request.nombres().trim())
                        .apellidos(request.apellidos().trim())
                        .build()));
    }

    private String normalizarTipoDocumento(String tipoDocumento) {
        return tipoDocumento.trim().toUpperCase();
    }

    private String normalizarNumeroDocumento(String numeroDocumento) {
        return numeroDocumento.trim();
    }
}
