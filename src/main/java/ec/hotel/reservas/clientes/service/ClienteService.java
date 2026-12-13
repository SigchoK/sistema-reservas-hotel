package ec.hotel.reservas.clientes.service;

import ec.hotel.reservas.clientes.dto.ClienteRequestDTO;
import ec.hotel.reservas.clientes.dto.ClienteResponseDTO;
import org.springframework.data.domain.Page;

public interface ClienteService {

    Page<ClienteResponseDTO> listar(int page, int size, String filtro);

    ClienteResponseDTO obtenerPorId(Long id);

    ClienteResponseDTO crear(ClienteRequestDTO request);

    ClienteResponseDTO actualizar(Long id, ClienteRequestDTO request);
}