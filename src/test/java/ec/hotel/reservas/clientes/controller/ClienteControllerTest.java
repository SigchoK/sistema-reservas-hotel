package ec.hotel.reservas.clientes.controller;

import ec.hotel.reservas.clientes.dto.ClienteResponseDTO;
import ec.hotel.reservas.clientes.service.ClienteService;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.habitaciones.dto.ReservaResponse;
import ec.hotel.reservas.habitaciones.service.ReservaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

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