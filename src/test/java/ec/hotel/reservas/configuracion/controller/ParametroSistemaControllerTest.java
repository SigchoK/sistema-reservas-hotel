package ec.hotel.reservas.configuracion.controller;

import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.configuracion.dto.ParametroResponse;
import ec.hotel.reservas.configuracion.dto.ParametroUpdateRequest;
import ec.hotel.reservas.configuracion.service.ParametroSistemaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParametroSistemaControllerTest {

    @Mock
    private ParametroSistemaService parametroService;

    @InjectMocks
    private ParametroSistemaController parametroController;

    @Test
    @DisplayName("listar, obtenerPorClave y actualizar devuelven 200 OK con ResponseRest")
    void endpointsDeParametros() {
        ParametroResponse iva = new ParametroResponse("IVA_PORCENTAJE", "15");
        ParametroUpdateRequest updateReq = new ParametroUpdateRequest("15");

        when(parametroService.listar()).thenReturn(List.of(iva));
        when(parametroService.obtenerPorClave("IVA_PORCENTAJE")).thenReturn(iva);
        when(parametroService.actualizar("IVA_PORCENTAJE", updateReq)).thenReturn(iva);

        ResponseEntity<ResponseRest<List<ParametroResponse>>> rListar = parametroController.listar();
        assertThat(rListar.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(rListar.getBody().getData()).containsExactly(iva);

        ResponseEntity<ResponseRest<ParametroResponse>> rGet = parametroController.obtenerPorClave("IVA_PORCENTAJE");
        assertThat(rGet.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(rGet.getBody().getData().valor()).isEqualTo("15");

        ResponseEntity<ResponseRest<ParametroResponse>> rPut = parametroController.actualizar("IVA_PORCENTAJE", updateReq);
        assertThat(rPut.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(rPut.getBody().getMessage()).isEqualTo("Parámetro actualizado correctamente");
    }
}