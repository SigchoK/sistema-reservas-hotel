package ec.hotel.reservas.facturacion.repository;

import ec.hotel.reservas.facturacion.model.Pago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    List<Pago> findByFacturaIdOrderByFechaHoraAscIdAsc(Long facturaId);
}
