package ec.hotel.reservas.configuracion.service;

import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.configuracion.dto.ParametroResponse;
import ec.hotel.reservas.configuracion.dto.ParametroUpdateRequest;
import ec.hotel.reservas.configuracion.model.ParametroSistema;
import ec.hotel.reservas.configuracion.repository.ParametroSistemaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ParametroSistemaServiceImpl implements ParametroSistemaService {

    private final ParametroSistemaRepository parametroSistemaRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ParametroResponse> listar() {
        return parametroSistemaRepository.findAllByOrderByClaveAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ParametroResponse obtenerPorClave(String clave) {
        return toResponse(buscarParametro(clave));
    }

    @Override
    @Transactional
    public ParametroResponse actualizar(String clave, ParametroUpdateRequest request) {
        ParametroSistema parametro = buscarParametro(clave);
        parametro.setValor(request.valor().trim());
        return toResponse(parametroSistemaRepository.save(parametro));
    }

    @Override
    @Transactional(readOnly = true)
    public String obtenerValor(String clave) {
        return buscarParametro(clave).getValor();
    }

    private ParametroSistema buscarParametro(String clave) {
        String claveNormalizada = clave.trim().toUpperCase();
        return parametroSistemaRepository.findById(claveNormalizada)
                .orElseThrow(() -> new ResourceNotFoundException("Parámetro del sistema no encontrado: " + claveNormalizada));
    }

    private ParametroResponse toResponse(ParametroSistema parametro) {
        return new ParametroResponse(parametro.getClave(), parametro.getValor());
    }
}