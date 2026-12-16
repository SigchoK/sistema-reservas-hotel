package ec.hotel.reservas.habitaciones.service;

import ec.hotel.reservas.habitaciones.dto.HuespedRequest;
import ec.hotel.reservas.habitaciones.model.Huesped;
import ec.hotel.reservas.habitaciones.repository.HuespedRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HuespedServiceImplTest {

    @Mock
    private HuespedRepository huespedRepository;

    @InjectMocks
    private HuespedServiceImpl huespedService;

    @Test
    @DisplayName("obtenerORegistrar devuelve el huésped existente sin volver a guardarlo")
    void devuelveHuespedExistente() {
        Huesped existente = Huesped.builder().id(3L).tipoDocumento("CEDULA").numeroDocumento("0102030405")
                .nombres("Ana").apellidos("Pérez").build();
        when(huespedRepository.findByTipoDocumentoAndNumeroDocumento("CEDULA", "0102030405"))
                .thenReturn(Optional.of(existente));

        Huesped resultado = huespedService.obtenerORegistrar(
                new HuespedRequest(" cedula ", " 0102030405 ", "Ana", "Pérez"));

        assertThat(resultado).isSameAs(existente);
        verify(huespedRepository, never()).save(any());
    }

    @Test
    @DisplayName("obtenerORegistrar registra un huésped nuevo con datos normalizados")
    void registraHuespedNuevo() {
        when(huespedRepository.findByTipoDocumentoAndNumeroDocumento("PASAPORTE", "AB123"))
                .thenReturn(Optional.empty());
        when(huespedRepository.save(any(Huesped.class))).thenAnswer(inv -> inv.getArgument(0));

        huespedService.obtenerORegistrar(new HuespedRequest("pasaporte", " AB123 ", " Luis ", " Mora "));

        ArgumentCaptor<Huesped> captor = ArgumentCaptor.forClass(Huesped.class);
        verify(huespedRepository).save(captor.capture());
        Huesped guardado = captor.getValue();
        assertThat(guardado.getTipoDocumento()).isEqualTo("PASAPORTE");
        assertThat(guardado.getNumeroDocumento()).isEqualTo("AB123");
        assertThat(guardado.getNombres()).isEqualTo("Luis");
        assertThat(guardado.getApellidos()).isEqualTo("Mora");
    }

    @Test
    @DisplayName("buscarPorDocumento normaliza el documento y devuelve vacío si no existe")
    void buscarPorDocumentoInexistente() {
        when(huespedRepository.findByTipoDocumentoAndNumeroDocumento("CEDULA", "999"))
                .thenReturn(Optional.empty());

        assertThat(huespedService.buscarPorDocumento("cedula", " 999 ")).isEmpty();
    }
}
