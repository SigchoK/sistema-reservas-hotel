package ec.hotel.reservas.configuracion.service;

import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.exception.ConflictException;
import ec.hotel.reservas.compartido.exception.ResourceNotFoundException;
import ec.hotel.reservas.configuracion.dto.CuentaContableRequest;
import ec.hotel.reservas.configuracion.dto.CuentaContableResponse;
import ec.hotel.reservas.configuracion.model.CuentaContable;
import ec.hotel.reservas.configuracion.model.TipoCuenta;
import ec.hotel.reservas.configuracion.repository.CuentaContableRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CuentaContableServiceImplTest {

    @Mock
    private CuentaContableRepository cuentaRepository;

    @InjectMocks
    private CuentaContableServiceImpl cuentaService;

    private static CuentaContable cuentaRaiz() {
        return CuentaContable.builder()
                .id(1L)
                .codigo("1")
                .nombre("Activo")
                .tipo(TipoCuenta.ACTIVO)
                .activa(true)
                .build();
    }

    private static CuentaContable cuentaHija(CuentaContable padre) {
        return CuentaContable.builder()
                .id(2L)
                .codigo("1.1")
                .nombre("Activo Corriente")
                .tipo(TipoCuenta.ACTIVO)
                .cuentaPadre(padre)
                .activa(true)
                .build();
    }

    @Test
    @DisplayName("listar aplica el método correcto del repositorio según combinación de filtros")
    void listarConTodasLasCombinacionesDeFiltros() {
        Pageable pageable = PageRequest.of(0, 20);
        CuentaContable raiz = cuentaRaiz();
        Page<CuentaContable> page = new PageImpl<>(List.of(raiz));

        when(cuentaRepository.findByTipoAndActiva(TipoCuenta.ACTIVO, true, pageable)).thenReturn(page);
        when(cuentaRepository.findByTipo(TipoCuenta.ACTIVO, pageable)).thenReturn(page);
        when(cuentaRepository.findByActiva(true, pageable)).thenReturn(page);
        when(cuentaRepository.findAll(pageable)).thenReturn(page);

        assertThat(cuentaService.listar(TipoCuenta.ACTIVO, true, pageable).getContent()).hasSize(1);
        assertThat(cuentaService.listar(TipoCuenta.ACTIVO, null, pageable).getContent()).hasSize(1);
        assertThat(cuentaService.listar(null, true, pageable).getContent()).hasSize(1);
        assertThat(cuentaService.listar(null, null, pageable).getContent()).hasSize(1);

        verify(cuentaRepository).findByTipoAndActiva(TipoCuenta.ACTIVO, true, pageable);
        verify(cuentaRepository).findByTipo(TipoCuenta.ACTIVO, pageable);
        verify(cuentaRepository).findByActiva(true, pageable);
        verify(cuentaRepository).findAll(pageable);
    }

    @Test
    @DisplayName("obtenerPorId mapea cuenta con padre y lanza 404 cuando no existe")
    void obtenerPorId() {
        CuentaContable padre = cuentaRaiz();
        CuentaContable hija = cuentaHija(padre);
        when(cuentaRepository.findById(2L)).thenReturn(Optional.of(hija));

        CuentaContableResponse resp = cuentaService.obtenerPorId(2L);
        assertThat(resp.codigo()).isEqualTo("1.1");
        assertThat(resp.cuentaPadreId()).isEqualTo(1L);
        assertThat(resp.cuentaPadreCodigo()).isEqualTo("1");

        when(cuentaRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> cuentaService.obtenerPorId(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("crear registra cuenta raíz activa por defecto cuando activa es null")
    void crearCuentaRaizConActivaPorDefecto() {
        CuentaContableRequest req = new CuentaContableRequest(" 2 ", " Pasivo ", TipoCuenta.PASIVO, null, null);
        when(cuentaRepository.existsByCodigo("2")).thenReturn(false);
        when(cuentaRepository.save(any(CuentaContable.class))).thenAnswer(inv -> {
            CuentaContable c = inv.getArgument(0);
            c.setId(5L);
            return c;
        });

        CuentaContableResponse resp = cuentaService.crear(req);

        assertThat(resp.id()).isEqualTo(5L);
        assertThat(resp.codigo()).isEqualTo("2");
        assertThat(resp.nombre()).isEqualTo("Pasivo");
        assertThat(resp.cuentaPadreId()).isNull();
        assertThat(resp.activa()).isTrue();
    }

    @Test
    @DisplayName("crear registra subcuenta asociada a cuenta padre y respeta activa=false")
    void crearSubcuentaConPadre() {
        CuentaContable padre = cuentaRaiz();
        CuentaContableRequest req = new CuentaContableRequest("1.1.03", "Caja Chica", TipoCuenta.ACTIVO, 1L, false);
        when(cuentaRepository.existsByCodigo("1.1.03")).thenReturn(false);
        when(cuentaRepository.findById(1L)).thenReturn(Optional.of(padre));
        when(cuentaRepository.save(any(CuentaContable.class))).thenAnswer(inv -> {
            CuentaContable c = inv.getArgument(0);
            c.setId(6L);
            return c;
        });

        CuentaContableResponse resp = cuentaService.crear(req);

        assertThat(resp.cuentaPadreId()).isEqualTo(1L);
        assertThat(resp.cuentaPadreCodigo()).isEqualTo("1");
        assertThat(resp.activa()).isFalse();
    }

    @Test
    @DisplayName("crear lanza ConflictException si el código ya existe y 404 si el padre no existe")
    void crearValidaDuplicidadYPadreInexistente() {
        when(cuentaRepository.existsByCodigo("1")).thenReturn(true);
        assertThatThrownBy(() -> cuentaService.crear(
                new CuentaContableRequest("1", "Activo", TipoCuenta.ACTIVO, null, true)))
                .isInstanceOf(ConflictException.class);

        when(cuentaRepository.existsByCodigo("1.9")).thenReturn(false);
        when(cuentaRepository.findById(88L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> cuentaService.crear(
                new CuentaContableRequest("1.9", "Otra", TipoCuenta.ACTIVO, 88L, true)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("88");
        verify(cuentaRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizar guarda cambios válidos y preserva activa si viene null")
    void actualizarExitoso() {
        CuentaContable padre = cuentaRaiz();
        CuentaContable hija = cuentaHija(padre);
        when(cuentaRepository.findById(2L)).thenReturn(Optional.of(hija));
        when(cuentaRepository.existsByCodigoAndIdNot("1.2", 2L)).thenReturn(false);
        when(cuentaRepository.findById(1L)).thenReturn(Optional.of(padre));
        when(cuentaRepository.save(hija)).thenReturn(hija);

        CuentaContableResponse resp = cuentaService.actualizar(
                2L, new CuentaContableRequest(" 1.2 ", " Activo No Corriente ", TipoCuenta.ACTIVO, 1L, null));

        assertThat(resp.codigo()).isEqualTo("1.2");
        assertThat(resp.nombre()).isEqualTo("Activo No Corriente");
        assertThat(resp.activa()).isTrue();
    }

    @Test
    @DisplayName("actualizar rechaza auto-referencia y ciclos en la jerarquía de cuentas")
    void actualizarRechazaAutoReferenciaYReferenciaCircular() {
        CuentaContable cuentaA = cuentaRaiz(); // id=1
        CuentaContable cuentaB = cuentaHija(cuentaA); // id=2, padre=A
        CuentaContable cuentaC = CuentaContable.builder()
                .id(3L).codigo("1.1.01").nombre("Caja").tipo(TipoCuenta.ACTIVO).cuentaPadre(cuentaB).activa(true).build();

        when(cuentaRepository.findById(1L)).thenReturn(Optional.of(cuentaA));
        when(cuentaRepository.existsByCodigoAndIdNot("1", 1L)).thenReturn(false);

        // Auto-referencia: id=1 con padreId=1
        assertThatThrownBy(() -> cuentaService.actualizar(
                1L, new CuentaContableRequest("1", "Activo", TipoCuenta.ACTIVO, 1L, true)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("sí misma");

        // Ciclo: id=1 con padreId=3 (3 -> 2 -> 1)
        when(cuentaRepository.findById(3L)).thenReturn(Optional.of(cuentaC));
        assertThatThrownBy(() -> cuentaService.actualizar(
                1L, new CuentaContableRequest("1", "Activo", TipoCuenta.ACTIVO, 3L, true)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("circular");
    }

    @Test
    @DisplayName("actualizar lanza 404 si la cuenta no existe y 409 si otro registro ya usa el código")
    void actualizarValidaNotFoundYConflicto() {
        when(cuentaRepository.findById(77L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> cuentaService.actualizar(
                77L, new CuentaContableRequest("9", "X", TipoCuenta.GASTO, null, true)))
                .isInstanceOf(ResourceNotFoundException.class);

        when(cuentaRepository.findById(1L)).thenReturn(Optional.of(cuentaRaiz()));
        when(cuentaRepository.existsByCodigoAndIdNot("4", 1L)).thenReturn(true);
        assertThatThrownBy(() -> cuentaService.actualizar(
                1L, new CuentaContableRequest("4", "Duplicada", TipoCuenta.INGRESO, null, true)))
                .isInstanceOf(ConflictException.class);
    }
}