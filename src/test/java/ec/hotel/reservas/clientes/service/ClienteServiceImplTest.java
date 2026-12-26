package ec.hotel.reservas.clientes.service;

import ec.hotel.reservas.clientes.dto.ClienteRequestDTO;
import ec.hotel.reservas.clientes.dto.ClienteResponseDTO;
import ec.hotel.reservas.clientes.model.Cliente;
import ec.hotel.reservas.clientes.repository.ClienteRepository;
import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClienteServiceImplTest {

    @Mock
    private ClienteRepository clienteRepository;

    @InjectMocks
    private ClienteServiceImpl clienteService;

    private static Cliente clienteBase() {
        return Cliente.builder()
                .id(1L)
                .tipoDocumento("CEDULA")
                .numeroDocumento("0912345678")
                .nombres("Carlos")
                .apellidos("Mendoza")
                .correo("carlos@ejemplo.com")
                .telefono("0991234567")
                .build();
    }

    @Test
    @DisplayName("listar sin filtro acota página/tamaño y delega en findAll ordenado por id")
    void listarSinFiltroAcotaPaginacion() {
        when(clienteRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(clienteBase())));

        Page<ClienteResponseDTO> resultado = clienteService.listar(-5, 300, "   ");

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(clienteRepository).findAll(captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(0);
        assertThat(captor.getValue().getPageSize()).isEqualTo(100);
        assertThat(captor.getValue().getSort()).isEqualTo(Sort.by("id").ascending());

        assertThat(resultado.getTotalElements()).isEqualTo(1);
        assertThat(resultado.getContent().get(0).getNumeroDocumento()).isEqualTo("0912345678");
    }

    @Test
    @DisplayName("listar con filtro normaliza a minúsculas sin espacios y delega en buscarPorFiltro")
    void listarConFiltroNormalizado() {
        when(clienteRepository.buscarPorFiltro(eq("mendoza"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(clienteBase())));

        Page<ClienteResponseDTO> resultado = clienteService.listar(0, 0, "  MeNdOzA  ");

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(clienteRepository).buscarPorFiltro(eq("mendoza"), captor.capture());
        assertThat(captor.getValue().getPageSize()).isEqualTo(1);
        assertThat(resultado.getContent()).hasSize(1);
        assertThat(resultado.getContent().get(0).getApellidos()).isEqualTo("Mendoza");
    }

    @Test
    @DisplayName("obtenerPorId devuelve el DTO cuando existe y lanza 404 si no existe")
    void obtenerPorIdExitosoYNoEncontrado() {
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(clienteBase()));

        ClienteResponseDTO dto = clienteService.obtenerPorId(1L);
        assertThat(dto.getId()).isEqualTo(1L);
        assertThat(dto.getNombres()).isEqualTo("Carlos");
        assertThat(dto.getCorreo()).isEqualTo("carlos@ejemplo.com");

        when(clienteRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> clienteService.obtenerPorId(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("crear normaliza tipoDocumento a mayúsculas, recorta campos y convierte opcionales vacíos a null")
    void crearClienteExitoso() {
        ClienteRequestDTO request = ClienteRequestDTO.builder()
                .tipoDocumento("  cedula ")
                .numeroDocumento(" 0987654321 ")
                .nombres("  María  ")
                .apellidos("  López ")
                .correo("   ")
                .telefono(null)
                .build();

        when(clienteRepository.existsByTipoDocumentoIgnoreCaseAndNumeroDocumento("CEDULA", "0987654321"))
                .thenReturn(false);
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(inv -> {
            Cliente c = inv.getArgument(0);
            c.setId(5L);
            return c;
        });

        ClienteResponseDTO creado = clienteService.crear(request);

        ArgumentCaptor<Cliente> captor = ArgumentCaptor.forClass(Cliente.class);
        verify(clienteRepository).save(captor.capture());
        Cliente guardado = captor.getValue();

        assertThat(guardado.getTipoDocumento()).isEqualTo("CEDULA");
        assertThat(guardado.getNumeroDocumento()).isEqualTo("0987654321");
        assertThat(guardado.getNombres()).isEqualTo("María");
        assertThat(guardado.getApellidos()).isEqualTo("López");
        assertThat(guardado.getCorreo()).isNull();
        assertThat(guardado.getTelefono()).isNull();
        assertThat(creado.getId()).isEqualTo(5L);
    }

    @Test
    @DisplayName("crear lanza ConflictException (409) si el documento ya está registrado")
    void crearRechazaDocumentoDuplicado() {
        ClienteRequestDTO request = ClienteRequestDTO.builder()
                .tipoDocumento("cedula")
                .numeroDocumento("0912345678")
                .nombres("Otro")
                .apellidos("Cliente")
                .build();

        when(clienteRepository.existsByTipoDocumentoIgnoreCaseAndNumeroDocumento("CEDULA", "0912345678"))
                .thenReturn(true);

        assertThatThrownBy(() -> clienteService.crear(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("CEDULA 0912345678");
        verify(clienteRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizar modifica datos válidos, valida duplicado en otro cliente y lanza 404 si no existe")
    void actualizarClienteYValidaciones() {
        Cliente existente = clienteBase();
        ClienteRequestDTO req = ClienteRequestDTO.builder()
                .tipoDocumento(" pasaporte ")
                .numeroDocumento(" AB-1234 ")
                .nombres(" Carlos Alberto ")
                .apellidos(" Mendoza Ruiz ")
                .correo("  nuevo@ejemplo.com  ")
                .telefono(" 0980000000 ")
                .build();

        when(clienteRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(clienteRepository.existsByTipoDocumentoIgnoreCaseAndNumeroDocumentoAndIdNot("PASAPORTE", "AB-1234", 1L))
                .thenReturn(false);
        when(clienteRepository.save(existente)).thenReturn(existente);

        ClienteResponseDTO actualizado = clienteService.actualizar(1L, req);

        assertThat(actualizado.getTipoDocumento()).isEqualTo("PASAPORTE");
        assertThat(actualizado.getNumeroDocumento()).isEqualTo("AB-1234");
        assertThat(actualizado.getNombres()).isEqualTo("Carlos Alberto");
        assertThat(actualizado.getCorreo()).isEqualTo("nuevo@ejemplo.com");
        assertThat(actualizado.getTelefono()).isEqualTo("0980000000");

        when(clienteRepository.existsByTipoDocumentoIgnoreCaseAndNumeroDocumentoAndIdNot("PASAPORTE", "AB-1234", 1L))
                .thenReturn(true);
        assertThatThrownBy(() -> clienteService.actualizar(1L, req))
                .isInstanceOf(ConflictException.class);

        when(clienteRepository.findById(77L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> clienteService.actualizar(77L, req))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
