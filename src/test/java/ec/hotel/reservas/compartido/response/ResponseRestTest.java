package ec.hotel.reservas.compartido.response;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ResponseRestTest {

    @Test
    @DisplayName("ok construye envoltorio con estado 200, mensaje, datos y timestamp")
    void okConstruyeRespuesta200() {
        ResponseRest<String> respuesta = ResponseRest.ok("Consulta exitosa", "contenido");

        assertThat(respuesta.getStatus()).isEqualTo(200);
        assertThat(respuesta.getMessage()).isEqualTo("Consulta exitosa");
        assertThat(respuesta.getData()).isEqualTo("contenido");
        assertThat(respuesta.getTimestamp()).isNotNull();
    }

    @Test
    @DisplayName("created construye envoltorio con estado 201, mensaje, datos y timestamp")
    void createdConstruyeRespuesta201() {
        ResponseRest<Long> respuesta = ResponseRest.created("Registro creado", 42L);

        assertThat(respuesta.getStatus()).isEqualTo(201);
        assertThat(respuesta.getMessage()).isEqualTo("Registro creado");
        assertThat(respuesta.getData()).isEqualTo(42L);
        assertThat(respuesta.getTimestamp()).isNotNull();
    }
}