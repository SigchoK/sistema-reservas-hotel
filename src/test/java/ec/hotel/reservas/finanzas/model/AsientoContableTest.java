package ec.hotel.reservas.finanzas.model;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.configuracion.model.CuentaContable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AsientoContableTest {

    private static final CuentaContable CAJA = CuentaContable.builder().id(3L).codigo("1.1.01").build();
    private static final CuentaContable GASTO = CuentaContable.builder().id(8L).codigo("5.1.01").build();

    @Test
    void asientoConDebeIgualAlHaberEstaCuadrado() {
        AsientoContable asiento = AsientoContable.builder().build();
        asiento.agregarLinea(LineaAsiento.alDebe(GASTO, new BigDecimal("150.00")));
        asiento.agregarLinea(LineaAsiento.alHaber(CAJA, new BigDecimal("150.0")));

        assertThat(asiento.estaCuadrado()).isTrue();
        assertThat(asiento.getLineas()).allMatch(linea -> linea.getAsiento() == asiento);
    }

    @Test
    void asientoConTotalesDistintosNoEstaCuadrado() {
        AsientoContable asiento = AsientoContable.builder().build();
        asiento.agregarLinea(LineaAsiento.alDebe(GASTO, new BigDecimal("150.00")));
        asiento.agregarLinea(LineaAsiento.alHaber(CAJA, new BigDecimal("100.00")));

        assertThat(asiento.estaCuadrado()).isFalse();
    }

    @Test
    void asientoSinLineasNoEstaCuadrado() {
        assertThat(AsientoContable.builder().build().estaCuadrado()).isFalse();
    }

    @Test
    void rechazaLineaConValorEnDebeYHaber() {
        AsientoContable asiento = AsientoContable.builder().build();
        LineaAsiento linea = LineaAsiento.builder()
                .cuenta(CAJA)
                .debe(new BigDecimal("10.00"))
                .haber(new BigDecimal("10.00"))
                .build();

        assertThatThrownBy(() -> asiento.agregarLinea(linea))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("debe");
        assertThat(asiento.getLineas()).isEmpty();
    }

    @Test
    void rechazaLineaSinValores() {
        AsientoContable asiento = AsientoContable.builder().build();

        assertThatThrownBy(() -> asiento.agregarLinea(LineaAsiento.builder().cuenta(CAJA).build()))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void rechazaLineaConValorNegativo() {
        AsientoContable asiento = AsientoContable.builder().build();

        assertThatThrownBy(() -> asiento.agregarLinea(LineaAsiento.alDebe(CAJA, new BigDecimal("-5.00"))))
                .isInstanceOf(BusinessException.class);
    }
}
