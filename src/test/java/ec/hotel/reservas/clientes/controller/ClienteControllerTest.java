package ec.hotel.reservas.clientes.controller;

import ec.hotel.reservas.clientes.dto.ClienteRequestDTO;
import ec.hotel.reservas.clientes.dto.ClienteResponseDTO;
import ec.hotel.reservas.clientes.service.ClienteService;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.habitaciones.dto.ReservaResponse;
import ec.hotel.reservas.habitaciones.service.ReservaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClienteControllerTest {

    @Mock
    private ClienteService clienteService;

    @Mock
    private ReservaService reservaService;

    @InjectMocks
    private ClienteController clienteController;

    private static ClienteResponseDTO clienteEjemplo() {
        return ClienteResponseDTO.builder()
                .id(1L)
                .tipoDocumento("CEDULA")
                .numeroDocumento("0912345678")
                .nombres("Carlos")
                .apellidos("Gómez")
                .correo("carlos@ejemplo.com")
                .build();
    }

    @Test
    @DisplayName("listar delega en ClienteService y retorna 200 OK con página de clientes")
    void listar_devuelve200ConPaginaDeClientes() {
        ClienteResponseDTO dto = clienteEjemplo();
        when(clienteService.listar(0, 10, "Carlos")).thenReturn(new PageImpl<>(List.of(dto)));

        ResponseEntity<ResponseRest<Page<ClienteResponseDTO>>> resp = clienteController.listar(0, 10, "Carlos");

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getStatus()).isEqualTo(200);
        assertThat(resp.getBody().getMessage()).isEqualTo("Clientes consultados exitosamente");
        assertThat(resp.getBody().getData().getContent()).containsExactly(dto);
    }

    @Test
    @DisplayName("crear delega en ClienteService y retorna 201 CREATED")
    void crear_devuelve201ConClienteRegistrado() {
        ClienteRequestDTO req = ClienteRequestDTO.builder()
                .tipoDocumento("CEDULA").numeroDocumento("0912345678")
                .nombres("Carlos").apellidos("Gómez").build();
        ClienteResponseDTO dto = clienteEjemplo();
        when(clienteService.crear(req)).thenReturn(dto);

        ResponseEntity<ResponseRest<ClienteResponseDTO>> resp = clienteController.crear(req);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getStatus()).isEqualTo(201);
        assertThat(resp.getBody().getData()).isEqualTo(dto);
    }

    @Test
    @DisplayName("obtenerPorId retorna 200 OK con el cliente encontrado")
    void obtenerPorId_devuelve200ConCliente() {
        ClienteResponseDTO dto = clienteEjemplo();
        when(clienteService.obtenerPorId(1L)).thenReturn(dto);

        ResponseEntity<ResponseRest<ClienteResponseDTO>> resp = clienteController.obtenerPorId(1L);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getData()).isEqualTo(dto);
    }

    @Test
    @DisplayName("actualizar delega en ClienteService y retorna 200 OK")
    void actualizar_devuelve200ConClienteActualizado() {
        ClienteRequestDTO req = ClienteRequestDTO.builder()
                .tipoDocumento("CEDULA").numeroDocumento("0912345678")
                .nombres("Carlos").apellidos("Gómez").build();
        ClienteResponseDTO dto = clienteEjemplo();
        when(clienteService.actualizar(1L, req)).thenReturn(dto);

        ResponseEntity<ResponseRest<ClienteResponseDTO>> resp = clienteController.actualizar(1L, req);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getMessage()).isEqualTo("Cliente actualizado exitosamente");
        assertThat(resp.getBody().getData()).isEqualTo(dto);
    }

    @Test
    void listarReservas_devuelveOkCuandoClienteExiste() {
        when(clienteService.obtenerPorId(1L))
                .thenReturn(ClienteResponseDTO.builder().id(1L).nombres("Carlos").apellidos("Gómez").build());
        when(reservaService.listar(isNull(), eq(1L), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(Page.empty());

        ResponseEntity<ResponseRest<Page<ReservaResponse>>> respuesta =
                clienteController.listarReservas(1L, 0, 10);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respuesta.getBody()).isNotNull();
        assertThat(respuesta.getBody().getStatus()).isEqualTo(200);
        verify(clienteService).obtenerPorId(1L);
        verify(reservaService).listar(isNull(), eq(1L), isNull(), isNull(), any(Pageable.class));
    }

    @Test
    void listarReservas_propagaNotFoundCuandoClienteNoExiste() {
        when(clienteService.obtenerPorId(999L))
                .thenThrow(new ResourceNotFoundException("Cliente no encontrado con id: 999"));

        assertThatThrownBy(() -> clienteController.listarReservas(999L, 0, 10))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(reservaService);
    }
}
