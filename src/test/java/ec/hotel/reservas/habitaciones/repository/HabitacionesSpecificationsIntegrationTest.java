package ec.hotel.reservas.habitaciones.repository;

import ec.hotel.reservas.clientes.model.Cliente;
import ec.hotel.reservas.clientes.repository.ClienteRepository;
import ec.hotel.reservas.habitaciones.dto.ReservaRequest;
import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.model.Habitacion;
import ec.hotel.reservas.habitaciones.model.Reserva;
import ec.hotel.reservas.habitaciones.service.ReservaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class HabitacionesSpecificationsIntegrationTest {

    @Autowired
    private HabitacionRepository habitacionRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private ReservaService reservaService;

    @Test
    @DisplayName("HabitacionSpecifications filtra correctamente por estado y tipo sin distinguir mayúsculas")
    void filtraHabitacionesPorEstadoYTipo() {
        habitacionRepository.save(Habitacion.builder()
                .codigo("SP-101").tipo("Suite").capacidad(2)
                .tarifa(new BigDecimal("120.00")).estado(EstadoHabitacion.OPERATIVA).build());
        habitacionRepository.save(Habitacion.builder()
                .codigo("SP-102").tipo("Suite").capacidad(2)
                .tarifa(new BigDecimal("120.00")).estado(EstadoHabitacion.FUERA_DE_SERVICIO).build());

        Specification<Habitacion> spec = HabitacionSpecifications.conEstado(EstadoHabitacion.OPERATIVA)
                .and(HabitacionSpecifications.conTipo("  SUITE "));

        List<Habitacion> resultado = habitacionRepository.findAll(spec);

        assertThat(resultado).extracting(Habitacion::getCodigo).contains("SP-101");
        assertThat(resultado).extracting(Habitacion::getCodigo).doesNotContain("SP-102");
    }

    @Test
    @DisplayName("ReservaSpecifications filtra correctamente por estado, cliente y rango de fechas")
    void filtraReservasPorEstadoClienteYFechas() {
        Cliente cliente = clienteRepository.save(Cliente.builder()
                .tipoDocumento("CEDULA").numeroDocumento("0977777777")
                .nombres("Sofía").apellidos("Vega").build());
        Habitacion hab = habitacionRepository.save(Habitacion.builder()
                .codigo("SP-201").tipo("Doble").capacidad(2)
                .tarifa(new BigDecimal("70.00")).estado(EstadoHabitacion.OPERATIVA).build());

        LocalDate entrada = LocalDate.now().plusDays(20);
        LocalDate salida = entrada.plusDays(4);
        Long reservaId = reservaService.registrarConfirmada(
                new ReservaRequest(cliente.getId(), hab.getId(), entrada, salida, 2)).id();

        Specification<Reserva> spec = ReservaSpecifications.conEstado(EstadoReserva.CONFIRMADA)
                .and(ReservaSpecifications.conCliente(cliente.getId()))
                .and(ReservaSpecifications.desde(entrada.plusDays(1)))
                .and(ReservaSpecifications.hasta(salida.minusDays(1)));

        List<Reserva> encontradas = reservaRepository.findAll(spec);

        assertThat(encontradas).extracting(Reserva::getId).containsExactly(reservaId);
    }
}
