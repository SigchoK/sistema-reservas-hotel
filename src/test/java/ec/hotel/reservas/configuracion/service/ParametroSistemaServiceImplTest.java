package ec.hotel.reservas.configuracion.service;

import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.configuracion.dto.ParametroResponse;
import ec.hotel.reservas.configuracion.dto.ParametroUpdateRequest;
import ec.hotel.reservas.configuracion.model.ParametroSistema;
import ec.hotel.reservas.configuracion.repository.ParametroSistemaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParametroSistemaServiceImplTest {

    @Mock
    private ParametroSistemaRepository parametroRepository;

    @InjectMocks
    private ParametroSistemaServiceImpl parametroService;

    @Test
    @DisplayName("listar devuelve todos los parámetros ordenados por clave")
    void listarParametros() {
        when(parametroRepository.findAllByOrderByClaveAsc()).thenReturn(List.of(
                ParametroSistema.builder().clave("IVA_PORCENTAJE").valor("15").build(),
                ParametroSistema.builder().clave("MONEDA").valor("USD").build()
        ));

        List<ParametroResponse> lista = parametroService.listar();

        assertThat(lista).hasSize(2);
        assertThat(lista.get(0)).isEqualTo(new ParametroResponse("IVA_PORCENTAJE", "15"));
        assertThat(lista.get(1)).isEqualTo(new ParametroResponse("MONEDA", "USD"));
    }

    @Test
    @DisplayName("obtenerPorClave normaliza la clave a mayúsculas y sin espacios")
    void obtenerPorClaveNormalizada() {
        ParametroSistema iva = ParametroSistema.builder().clave("IVA_PORCENTAJE").valor("15").build();
        when(parametroRepository.findById("IVA_PORCENTAJE")).thenReturn(Optional.of(iva));

        ParametroResponse resp = parametroService.obtenerPorClave("  iva_porcentaje  ");

        assertThat(resp.clave()).isEqualTo("IVA_PORCENTAJE");
        assertThat(resp.valor()).isEqualTo("15");
    }

    @Test
    @DisplayName("obtenerPorClave lanza ResourceNotFoundException si la clave no existe")
    void obtenerPorClaveNoEncontrada() {
        when(parametroRepository.findById("CLAVE_INEXISTENTE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> parametroService.obtenerPorClave("clave_inexistente"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("CLAVE_INEXISTENTE");
    }

    @Test
    @DisplayName("actualizar recorta el valor nuevo y persiste el parámetro")
    void actualizarParametro() {
        ParametroSistema parametro = ParametroSistema.builder().clave("IVA_PORCENTAJE").valor("12").build();
        when(parametroRepository.findById("IVA_PORCENTAJE")).thenReturn(Optional.of(parametro));
        when(parametroRepository.save(parametro)).thenReturn(parametro);

        ParametroResponse resp = parametroService.actualizar("iva_porcentaje", new ParametroUpdateRequest("  15  "));

        assertThat(parametro.getValor()).isEqualTo("15");
        assertThat(resp).isEqualTo(new ParametroResponse("IVA_PORCENTAJE", "15"));
        verify(parametroRepository).save(parametro);
    }

    @Test
    @DisplayName("obtenerValor devuelve el valor textual del parámetro buscado")
    void obtenerValorParametro() {
        ParametroSistema moneda = ParametroSistema.builder().clave("MONEDA").valor("USD").build();
        when(parametroRepository.findById("MONEDA")).thenReturn(Optional.of(moneda));

        assertThat(parametroService.obtenerValor(" moneda ")).isEqualTo("USD");
    }
}