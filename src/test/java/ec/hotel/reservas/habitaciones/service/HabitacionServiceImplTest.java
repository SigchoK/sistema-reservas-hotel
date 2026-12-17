package ec.hotel.reservas.habitaciones.service;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.habitaciones.dto.HabitacionRequest;
import ec.hotel.reservas.habitaciones.dto.HabitacionResponse;
import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import ec.hotel.reservas.habitaciones.model.EstadoReserva;
import ec.hotel.reservas.habitaciones.model.Habitacion;
import ec.hotel.reservas.habitaciones.repository.HabitacionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HabitacionServiceImplTest {

    private static final Pageable PAGINA = PageRequest.of(0, 10);

    @Mock
    private HabitacionRepository habitacionRepository;

    @InjectMocks
    private HabitacionServiceImpl habitacionService;

    private static HabitacionRequest request(String codigo, Integer capacidad, String tarifa, EstadoHabitacion estado) {
        return new HabitacionRequest(codigo, "Doble", capacidad, tarifa == null ? null : new BigDecimal(tarifa), estado);
    }

    private static Habitacion habitacion(Long id, String codigo, EstadoHabitacion estado) {
        return Habitacion.builder()
                .id(id)
                .codigo(codigo)
                .tipo("Doble")
                .capacidad(2)
                .tarifa(new BigDecimal("80.00"))
                .estado(estado)
                .build();
    }

    @Nested
    @DisplayName("crear")
    class Crear {

        @Test
        @DisplayName("registra la habitación normalizando el código y asumiendo OPERATIVA si no se envía estado")
        void creaHabitacionConEstadoPorDefecto() {
            when(habitacionRepository.existsByCodigoIgnoreCase("H-101")).thenReturn(false);
            when(habitacionRepository.save(any(Habitacion.class))).thenAnswer(inv -> {
                Habitacion h = inv.getArgument(0);
                h.setId(1L);
                return h;
            });

            HabitacionResponse respuesta = habitacionService.crear(request("  h-101 ", 2, "80.00", null));

            ArgumentCaptor<Habitacion> captor = ArgumentCaptor.forClass(Habitacion.class);
            verify(habitacionRepository).save(captor.capture());
            assertThat(captor.getValue().getCodigo()).isEqualTo("H-101");
            assertThat(captor.getValue().getEstado()).isEqualTo(EstadoHabitacion.OPERATIVA);
            assertThat(respuesta.id()).isEqualTo(1L);
            assertThat(respuesta.tarifa()).isEqualByComparingTo("80.00");
        }

        @Test
        @DisplayName("respeta el estado FUERA_DE_SERVICIO cuando se envía")
        void creaHabitacionFueraDeServicio() {
            when(habitacionRepository.existsByCodigoIgnoreCase("H-102")).thenReturn(false);
            when(habitacionRepository.save(any(Habitacion.class))).thenAnswer(inv -> inv.getArgument(0));

            HabitacionResponse respuesta =
                    habitacionService.crear(request("H-102", 2, "80.00", EstadoHabitacion.FUERA_DE_SERVICIO));

            assertThat(respuesta.estado()).isEqualTo(EstadoHabitacion.FUERA_DE_SERVICIO);
        }

        @Test
        @DisplayName("lanza ConflictException (409) si el código ya existe")
        void rechazaCodigoDuplicado() {
            when(habitacionRepository.existsByCodigoIgnoreCase("H-101")).thenReturn(true);

            assertThatThrownBy(() -> habitacionService.crear(request("H-101", 2, "80.00", null)))
                    .isInstanceOf(ConflictException.class)
                    .hasMessageContaining("H-101");
            verify(habitacionRepository, never()).save(any());
        }

        @Test
        @DisplayName("lanza BusinessException (422) si la capacidad no es mayor a 0")
        void rechazaCapacidadInvalida() {
            assertThatThrownBy(() -> habitacionService.crear(request("H-101", 0, "80.00", null)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("capacidad");
            verifyNoInteractions(habitacionRepository);
        }

        @Test
        @DisplayName("lanza BusinessException (422) si la tarifa no es mayor a 0")
        void rechazaTarifaInvalida() {
            assertThatThrownBy(() -> habitacionService.crear(request("H-101", 2, "0.00", null)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("tarifa");
            verifyNoInteractions(habitacionRepository);
        }
    }

    @Nested
    @DisplayName("actualizar")
    class Actualizar {

        @Test
        @DisplayName("actualiza los datos y conserva el estado actual si no se envía")
        void actualizaConservandoEstado() {
            Habitacion existente = habitacion(5L, "H-101", EstadoHabitacion.FUERA_DE_SERVICIO);
            when(habitacionRepository.findById(5L)).thenReturn(Optional.of(existente));
            when(habitacionRepository.existsByCodigoIgnoreCaseAndIdNot("H-201", 5L)).thenReturn(false);
            when(habitacionRepository.save(existente)).thenReturn(existente);

            HabitacionResponse respuesta = habitacionService.actualizar(5L,
                    new HabitacionRequest("h-201", " Suite ", 4, new BigDecimal("150.50"), null));

            assertThat(respuesta.codigo()).isEqualTo("H-201");
            assertThat(respuesta.tipo()).isEqualTo("Suite");
            assertThat(respuesta.capacidad()).isEqualTo(4);
            assertThat(respuesta.tarifa()).isEqualByComparingTo("150.50");
            assertThat(respuesta.estado()).isEqualTo(EstadoHabitacion.FUERA_DE_SERVICIO);
        }

        @Test
        @DisplayName("lanza ResourceNotFoundException (404) si la habitación no existe")
        void rechazaHabitacionInexistente() {
            when(habitacionRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> habitacionService.actualizar(99L, request("H-101", 2, "80.00", null)))
                    .isInstanceOf(ResourceNotFoundException.class);
            verify(habitacionRepository, never()).save(any());
        }

        @Test
        @DisplayName("lanza ConflictException (409) si el código pertenece a otra habitación")
        void rechazaCodigoDeOtraHabitacion() {
            when(habitacionRepository.findById(5L))
                    .thenReturn(Optional.of(habitacion(5L, "H-101", EstadoHabitacion.OPERATIVA)));
            when(habitacionRepository.existsByCodigoIgnoreCaseAndIdNot("H-102", 5L)).thenReturn(true);

            assertThatThrownBy(() -> habitacionService.actualizar(5L, request("H-102", 2, "80.00", null)))
                    .isInstanceOf(ConflictException.class);
            verify(habitacionRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("consultas")
    class Consultas {

        @Test
        @DisplayName("obtenerPorId lanza ResourceNotFoundException (404) si no existe")
        void obtenerPorIdInexistente() {
            when(habitacionRepository.findById(7L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> habitacionService.obtenerPorId(7L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("7");
        }

        @Test
        @DisplayName("listar aplica la especificación y mapea a DTO paginado")
        void listarConFiltros() {
            Page<Habitacion> pagina = new PageImpl<>(List.of(habitacion(1L, "H-101", EstadoHabitacion.OPERATIVA)));
            when(habitacionRepository.findAll(ArgumentMatchers.<Specification<Habitacion>>any(), eq(PAGINA)))
                    .thenReturn(pagina);

            Page<HabitacionResponse> resultado = habitacionService.listar(EstadoHabitacion.OPERATIVA, "doble", PAGINA);

            assertThat(resultado.getTotalElements()).isEqualTo(1);
            assertThat(resultado.getContent().get(0).codigo()).isEqualTo("H-101");
        }
    }

    @Nested
    @DisplayName("consultarDisponibilidad")
    class Disponibilidad {

        @Test
        @DisplayName("consulta las habitaciones OPERATIVAS sin reservas CONFIRMADA o EN_CURSO en el rango")
        void devuelveOperativas() {
            LocalDate entrada = LocalDate.of(2026, 12, 20);
            when(habitacionRepository.findDisponibles(EstadoHabitacion.OPERATIVA, EstadoReserva.OCUPAN_HABITACION,
                    entrada, entrada.plusDays(3), PAGINA))
                    .thenReturn(new PageImpl<>(List.of(habitacion(1L, "H-101", EstadoHabitacion.OPERATIVA))));

            Page<HabitacionResponse> resultado =
                    habitacionService.consultarDisponibilidad(entrada, entrada.plusDays(3), PAGINA);

            assertThat(resultado.getContent())
                    .extracting(HabitacionResponse::estado)
                    .containsOnly(EstadoHabitacion.OPERATIVA);
        }

        @Test
        @DisplayName("lanza BusinessException (422) si la salida es igual a la entrada")
        void rechazaSalidaIgualEntrada() {
            LocalDate fecha = LocalDate.of(2026, 12, 20);

            assertThatThrownBy(() -> habitacionService.consultarDisponibilidad(fecha, fecha, PAGINA))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("posterior");
            verifyNoInteractions(habitacionRepository);
        }

        @Test
        @DisplayName("lanza BusinessException (422) si la salida es anterior a la entrada")
        void rechazaSalidaAnterior() {
            LocalDate entrada = LocalDate.of(2026, 12, 20);

            assertThatThrownBy(() -> habitacionService.consultarDisponibilidad(entrada, entrada.minusDays(1), PAGINA))
                    .isInstanceOf(BusinessException.class);
            verifyNoInteractions(habitacionRepository);
        }

        @Test
        @DisplayName("lanza BusinessException (422) si falta alguna fecha")
        void rechazaFechasNulas() {
            assertThatThrownBy(() -> habitacionService.consultarDisponibilidad(null, LocalDate.now(), PAGINA))
                    .isInstanceOf(BusinessException.class);
            verifyNoInteractions(habitacionRepository);
        }
    }
}
