package ec.hotel.reservas.facturacion.model;

import ec.hotel.reservas.compartido.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FacturaTest {

    private static Factura facturaConDetalle(String noches, String tarifa, String iva) {
        Factura factura = Factura.builder().numero("001-001-000000001").build();
        factura.agregarDetalle(DetalleFactura.builder()
                .descripcion("Hospedaje")
                .cantidad(new BigDecimal(noches))
                .precioUnitario(new BigDecimal(tarifa))
                .build());
        factura.calcularTotales(new BigDecimal(iva));
        return factura;
    }

    private static Pago pago(String monto) {
        return Pago.builder().monto(new BigDecimal(monto)).metodo(MetodoPago.EFECTIVO).build();
    }

    @Test
    void calculaSubtotalImpuestoYTotal() {
        Factura factura = facturaConDetalle("3", "80.00", "15");

        assertThat(factura.getSubtotal()).isEqualByComparingTo("240.00");
        assertThat(factura.getImpuesto()).isEqualByComparingTo("36.00");
        assertThat(factura.getTotal()).isEqualByComparingTo("276.00");
        assertThat(factura.getEstado()).isEqualTo(EstadoFactura.EMITIDA);
        assertThat(factura.calcularSaldo()).isEqualByComparingTo("276.00");
    }

    @Test
    void redondeaElImpuestoADosDecimales() {
        Factura factura = facturaConDetalle("1", "33.33", "15");

        assertThat(factura.getImpuesto()).isEqualByComparingTo("5.00");
        assertThat(factura.getTotal()).isEqualByComparingTo("38.33");
    }

    @Test
    void rechazaCalcularTotalesSinDetalles() {
        Factura factura = Factura.builder().build();

        assertThatThrownBy(() -> factura.calcularTotales(new BigDecimal("15")))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void pagoParcialDejaSaldoYEstadoPagoParcial() {
        Factura factura = facturaConDetalle("3", "80.00", "15");

        factura.aplicarPago(pago("100.00"));

        assertThat(factura.calcularSaldo()).isEqualByComparingTo("176.00");
        assertThat(factura.getEstado()).isEqualTo(EstadoFactura.PAGO_PARCIAL);
    }

    @Test
    void pagoTotalDejaEstadoPagada() {
        Factura factura = facturaConDetalle("3", "80.00", "15");

        factura.aplicarPago(pago("100.00"));
        factura.aplicarPago(pago("176.00"));

        assertThat(factura.calcularSaldo()).isEqualByComparingTo("0.00");
        assertThat(factura.getEstado()).isEqualTo(EstadoFactura.PAGADA);
    }

    @Test
    void rechazaMontoMayorAlSaldo() {
        Factura factura = facturaConDetalle("3", "80.00", "15");

        assertThatThrownBy(() -> factura.validarMontoPago(new BigDecimal("276.01")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("saldo");
    }

    @Test
    void rechazaMontoNoPositivo() {
        Factura factura = facturaConDetalle("3", "80.00", "15");

        assertThatThrownBy(() -> factura.validarMontoPago(BigDecimal.ZERO)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> factura.validarMontoPago(null)).isInstanceOf(BusinessException.class);
    }

    @Test
    void aceptaMontoIgualAlSaldo() {
        Factura factura = facturaConDetalle("3", "80.00", "15");

        factura.validarMontoPago(new BigDecimal("276.00"));
    }
}
