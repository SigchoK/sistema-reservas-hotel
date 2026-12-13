package ec.hotel.reservas.configuracion.repository;

import ec.hotel.reservas.configuracion.model.CuentaContable;
import ec.hotel.reservas.configuracion.model.TipoCuenta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CuentaContableRepository extends JpaRepository<CuentaContable, Long> {

    Optional<CuentaContable> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);

    Page<CuentaContable> findByTipo(TipoCuenta tipo, Pageable pageable);

    Page<CuentaContable> findByActiva(Boolean activa, Pageable pageable);

    Page<CuentaContable> findByTipoAndActiva(TipoCuenta tipo, Boolean activa, Pageable pageable);
}