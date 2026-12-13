package ec.hotel.reservas.clientes.service;

import ec.hotel.reservas.clientes.dto.ClienteRequestDTO;
import ec.hotel.reservas.clientes.dto.ClienteResponseDTO;
import ec.hotel.reservas.clientes.model.Cliente;
import ec.hotel.reservas.clientes.repository.ClienteRepository;
import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ClienteServiceImpl implements ClienteService {

    private final ClienteRepository clienteRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<ClienteResponseDTO> listar(int page, int size, String filtro) {
        int paginaSegura = Math.max(page, 0);
        int tamanioSeguro = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(paginaSegura, tamanioSeguro, Sort.by("id").ascending());

        Page<Cliente> resultado;
        if (filtro == null || filtro.isBlank()) {
            resultado = clienteRepository.findAll(pageable);
        } else {
            resultado = clienteRepository.buscarPorFiltro(filtro.trim().toLowerCase(), pageable);
        }

        return resultado.map(this::toResponseDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteResponseDTO obtenerPorId(Long id) {
        Cliente cliente = buscarEntidadPorId(id);
        return toResponseDTO(cliente);
    }

    @Override
    @Transactional
    public ClienteResponseDTO crear(ClienteRequestDTO request) {
        String tipoDocumento = request.getTipoDocumento().trim().toUpperCase();
        String numeroDocumento = request.getNumeroDocumento().trim();

        if (clienteRepository.existsByTipoDocumentoIgnoreCaseAndNumeroDocumento(tipoDocumento, numeroDocumento)) {
            throw new ConflictException(
                    "Ya existe un cliente registrado con el documento " + tipoDocumento + " " + numeroDocumento
            );
        }

        Cliente cliente = Cliente.builder()
                .tipoDocumento(tipoDocumento)
                .numeroDocumento(numeroDocumento)
                .nombres(request.getNombres().trim())
                .apellidos(request.getApellidos().trim())
                .correo(normalizarOpcional(request.getCorreo()))
                .telefono(normalizarOpcional(request.getTelefono()))
                .build();

        return toResponseDTO(clienteRepository.save(cliente));
    }

    @Override
    @Transactional
    public ClienteResponseDTO actualizar(Long id, ClienteRequestDTO request) {
        Cliente cliente = buscarEntidadPorId(id);

        String tipoDocumento = request.getTipoDocumento().trim().toUpperCase();
        String numeroDocumento = request.getNumeroDocumento().trim();

        if (clienteRepository.existsByTipoDocumentoIgnoreCaseAndNumeroDocumentoAndIdNot(
                tipoDocumento, numeroDocumento, id)) {
            throw new ConflictException(
                    "Ya existe otro cliente registrado con el documento " + tipoDocumento + " " + numeroDocumento
            );
        }

        cliente.setTipoDocumento(tipoDocumento);
        cliente.setNumeroDocumento(numeroDocumento);
        cliente.setNombres(request.getNombres().trim());
        cliente.setApellidos(request.getApellidos().trim());
        cliente.setCorreo(normalizarOpcional(request.getCorreo()));
        cliente.setTelefono(normalizarOpcional(request.getTelefono()));

        return toResponseDTO(clienteRepository.save(cliente));
    }

    private Cliente buscarEntidadPorId(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado con id: " + id));
    }

    private String normalizarOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }

    private ClienteResponseDTO toResponseDTO(Cliente cliente) {
        return ClienteResponseDTO.builder()
                .id(cliente.getId())
                .tipoDocumento(cliente.getTipoDocumento())
                .numeroDocumento(cliente.getNumeroDocumento())
                .nombres(cliente.getNombres())
                .apellidos(cliente.getApellidos())
                .correo(cliente.getCorreo())
                .telefono(cliente.getTelefono())
                .build();
    }
}