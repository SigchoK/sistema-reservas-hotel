package ec.hotel.reservas.habitaciones.controller;

import ec.hotel.reservas.compartido.response.ResponseRest;
import ec.hotel.reservas.habitaciones.dto.HabitacionRequest;
import ec.hotel.reservas.habitaciones.dto.HabitacionResponse;
import ec.hotel.reservas.habitaciones.model.EstadoHabitacion;
import ec.hotel.reservas.habitaciones.service.HabitacionService;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HabitacionControllerTest {

    @Mock
    private HabitacionService habitacionService;

    @InjectMocks
    private HabitacionController habitacionController;

    private static HabitacionResponse habitacionEjemplo() {
        return new HabitacionResponse(1L, "101", "Doble", 2, new BigDecimal("80.00"), EstadoHabitacion.OPERATIVA);
    }

    @Test
    @DisplayName("listar acota paginación y delega filtros de estado y tipo")
    void listarHabitaciones() {
        HabitacionResponse dto = habitacionEjemplo();
        when(habitacionService.listar(eq(EstadoHabitacion.OPERATIVA), eq("Doble"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(dto)));

        ResponseEntity<ResponseRest<Page<HabitacionResponse>>> resp =
                habitacionController.listar(-2, 500, EstadoHabitacion.OPERATIVA, "Doble");

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(habitacionService).listar(eq(EstadoHabitacion.OPERATIVA), eq("Doble"), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(0);
        assertThat(captor.getValue().getPageSize()).isEqualTo(100);
        assertThat(captor.getValue().getSort()).isEqualTo(Sort.by("id").ascending());
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getData().getContent()).containsExactly(dto);
    }

    @Test
    @DisplayName("consultarDisponibilidad devuelve 200 OK con las habitaciones libres en el rango")
    void consultarDisponibilidad() {
        LocalDate entrada = LocalDate.of(2026, 12, 20);
        LocalDate salida = LocalDate.of(2026, 12, 23);
        HabitacionResponse dto = habitacionEjemplo();
        when(habitacionService.consultarDisponibilidad(eq(entrada), eq(salida), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(dto)));

        ResponseEntity<ResponseRest<Page<HabitacionResponse>>> resp =
                habitacionController.consultarDisponibilidad(entrada, salida, 0, 0);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(habitacionService).consultarDisponibilidad(eq(entrada), eq(salida), captor.capture());
        assertThat(captor.getValue().getPageSize()).isEqualTo(1);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getData().getContent()).containsExactly(dto);
    }

    @Test
    @DisplayName("crear, obtenerPorId y actualizar devuelven 201 y 200 respectivamente")
    void crearConsultarYActualizar() {
        HabitacionRequest req = new HabitacionRequest("101", "Doble", 2, new BigDecimal("80.00"), EstadoHabitacion.OPERATIVA);
        HabitacionResponse dto = habitacionEjemplo();

        when(habitacionService.crear(req)).thenReturn(dto);
        when(habitacionService.obtenerPorId(1L)).thenReturn(dto);
        when(habitacionService.actualizar(1L, req)).thenReturn(dto);

        ResponseEntity<ResponseRest<HabitacionResponse>> rCrear = habitacionController.crear(req);
        assertThat(rCrear.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(rCrear.getBody().getStatus()).isEqualTo(201);
        assertThat(rCrear.getBody().getData()).isEqualTo(dto);

        assertThat(habitacionController.obtenerPorId(1L).getBody().getData()).isEqualTo(dto);
        assertThat(habitacionController.actualizar(1L, req).getBody().getMessage())
                .isEqualTo("Habitación actualizada correctamente");
    }
}

