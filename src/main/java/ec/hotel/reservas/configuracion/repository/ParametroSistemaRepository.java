package ec.hotel.reservas.configuracion.repository;

import ec.hotel.reservas.configuracion.model.ParametroSistema;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ParametroSistemaRepository extends JpaRepository<ParametroSistema, String> {

    List<ParametroSistema> findAllByOrderByClaveAsc();
}