package ec.hotel.reservas.facturacion.service;

import ec.hotel.reservas.clientes.model.Cliente;
import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.configuracion.service.ParametroSistemaService;
import ec.hotel.reservas.facturacion.dto.FacturaDetalleResponse;
import ec.hotel.reservas.facturacion.dto.FacturaRequest;
import ec.hotel.reservas.facturacion.dto.FacturaResponse;
import ec.hotel.reservas.facturacion.model.EstadoFactura;
import ec.hotel.reservas.facturacion.model.Factura;
import ec.hotel.reservas.facturacion.repository.FacturaRepository;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.model.Habitacion;
import ec.hotel.reservas.habitaciones.model.Reserva;
import ec.hotel.reservas.habitaciones.repository.ReservaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacturaServiceImplTest {

    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-16T15:00:00Z"), ZoneOffset.UTC);
    private static final Pageable PAGINA = PageRequest.of(0, 10);
    private static final LocalDate ENTRADA = LocalDate.of(2026, 12, 10);

    @Mock
    private FacturaRepository facturaRepository;

    @Mock
    private ReservaRepository reservaRepository;

    @Mock
    private ParametroSistemaService parametroSistemaService;

    private FacturaServiceImpl facturaService;

    private FacturaServiceImpl servicio() {
        if (facturaService == null) {
            facturaService = new FacturaServiceImpl(facturaRepository, reservaRepository, parametroSistemaService, RELOJ);
        }
        return facturaService;
    }

    private static Reserva reserva(Long id, EstadoReserva estado) {
        return Reserva.builder()
                .id(id)
                .cliente(Cliente.builder().id(15L).nombres("Carlos").apellidos("Gómez").build())
                .habitacion(Habitacion.builder().id(8L).codigo("H-101").build())
                .fechaEntrada(ENTRADA)
                .fechaSalida(ENTRADA.plusDays(3))
                .cantidadHuespedes(2)
                .tarifaPactada(new BigDecimal("80.00"))
                .estado(estado)
                .build();
    }

    @Nested
    @DisplayName("emitir")
    class Emitir {

        @Test
        @DisplayName("calcula noches × tarifa pactada, IVA del parámetro y genera el número secuencial")
        void emiteFactura() {
            when(reservaRepository.findById(25L)).thenReturn(Optional.of(reserva(25L, EstadoReserva.FINALIZADA)));
            when(facturaRepository.existsByReservaId(25L)).thenReturn(false);
            when(facturaRepository.count()).thenReturn(4L);
            when(parametroSistemaService.obtenerValor(FacturaServiceImpl.CLAVE_IVA)).thenReturn("15");
            when(facturaRepository.save(any(Factura.class))).thenAnswer(inv -> {
                Factura f = inv.getArgument(0);
                f.setId(1L);
                return f;
            });

            FacturaDetalleResponse respuesta = servicio().emitir(new FacturaRequest(25L));

            assertThat(respuesta.numero()).isEqualTo("001-001-000000005");
            assertThat(respuesta.fechaEmision()).isEqualTo(LocalDate.of(2026, 12, 16));
            assertThat(respuesta.detalles()).hasSize(1);
            assertThat(respuesta.detalles().get(0).cantidad()).isEqualByComparingTo("3");
            assertThat(respuesta.detalles().get(0).precioUnitario()).isEqualByComparingTo("80.00");
            assertThat(respuesta.detalles().get(0).descripcion()).contains("H-101").contains("3 noches");
            assertThat(respuesta.subtotal()).isEqualByComparingTo("240.00");
            assertThat(respuesta.impuesto()).isEqualByComparingTo("36.00");
            assertThat(respuesta.total()).isEqualByComparingTo("276.00");
            assertThat(respuesta.saldoPendiente()).isEqualByComparingTo("276.00");
            assertThat(respuesta.estado()).isEqualTo(EstadoFactura.EMITIDA);
            assertThat(respuesta.clienteNombre()).isEqualTo("Carlos Gómez");
        }

        @Test
        @DisplayName("lanza ResourceNotFoundException (404) si la reserva no existe")
        void rechazaReservaInexistente() {
            when(reservaRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio().emitir(new FacturaRequest(99L)))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("99");
            verifyNoInteractions(facturaRepository);
        }

        @Test
        @DisplayName("lanza BusinessException (422) si la reserva está CANCELADA")
        void rechazaReservaCancelada() {
            when(reservaRepository.findById(25L)).thenReturn(Optional.of(reserva(25L, EstadoReserva.CANCELADA)));

            assertThatThrownBy(() -> servicio().emitir(new FacturaRequest(25L)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("CANCELADA");
            verifyNoInteractions(facturaRepository);
        }

        @Test
        @DisplayName("lanza ConflictException (409) si la reserva ya tiene factura")
        void rechazaReservaYaFacturada() {
            when(reservaRepository.findById(25L)).thenReturn(Optional.of(reserva(25L, EstadoReserva.CONFIRMADA)));
            when(facturaRepository.existsByReservaId(25L)).thenReturn(true);

            assertThatThrownBy(() -> servicio().emitir(new FacturaRequest(25L)))
                    .isInstanceOf(ConflictException.class);
            verify(facturaRepository, never()).save(any());
        }

        @Test
        @DisplayName("lanza BusinessException (422) si el parámetro IVA no es numérico")
        void rechazaIvaInvalido() {
            when(reservaRepository.findById(25L)).thenReturn(Optional.of(reserva(25L, EstadoReserva.CONFIRMADA)));
            when(facturaRepository.existsByReservaId(25L)).thenReturn(false);
            when(facturaRepository.count()).thenReturn(0L);
            when(parametroSistemaService.obtenerValor(FacturaServiceImpl.CLAVE_IVA)).thenReturn("quince");

            assertThatThrownBy(() -> servicio().emitir(new FacturaRequest(25L)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("IVA_PORCENTAJE");
            verify(facturaRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("consultas")
    class Consultas {

        @Test
        @DisplayName("obtenerPorId lanza ResourceNotFoundException (404) si no existe")
        void obtenerPorIdInexistente() {
            when(facturaRepository.findById(7L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> servicio().obtenerPorId(7L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("listar aplica los filtros y mapea a DTO paginado")
        void listarConFiltros() {
            Factura factura = Factura.builder()
                    .id(1L)
                    .numero("001-001-000000001")
                    .reserva(reserva(25L, EstadoReserva.FINALIZADA))
                    .fechaEmision(LocalDate.of(2026, 12, 16))
                    .build();
            Page<Factura> pagina = new PageImpl<>(List.of(factura));
            when(facturaRepository.findAll(ArgumentMatchers.<Specification<Factura>>any(), eq(PAGINA)))
                    .thenReturn(pagina);

            Page<FacturaResponse> resultado = servicio().listar(EstadoFactura.EMITIDA,
                    LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), PAGINA);

            assertThat(resultado.getContent()).extracting(FacturaResponse::reservaId).containsExactly(25L);
        }

        @Test
        @DisplayName("listar sin filtros o con un solo extremo del rango consulta el repositorio")
        void listarConFiltrosParciales() {
            when(facturaRepository.findAll(ArgumentMatchers.<Specification<Factura>>any(), eq(PAGINA)))
                    .thenReturn(Page.empty());

            assertThat(servicio().listar(null, null, null, PAGINA)).isEmpty();
            assertThat(servicio().listar(null, LocalDate.of(2026, 12, 1), null, PAGINA)).isEmpty();
            assertThat(servicio().listar(EstadoFactura.PAGADA, null, LocalDate.of(2026, 12, 31), PAGINA)).isEmpty();

            verify(facturaRepository, times(3))
                    .findAll(ArgumentMatchers.<Specification<Factura>>any(), eq(PAGINA));
        }

        @Test
        @DisplayName("listar lanza BusinessException (422) si 'hasta' es anterior a 'desde'")
        void rechazaRangoInvalido() {
            assertThatThrownBy(() -> servicio().listar(null,
                    LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1), PAGINA))
                    .isInstanceOf(BusinessException.class);
            verifyNoInteractions(facturaRepository);
        }
    }
}
