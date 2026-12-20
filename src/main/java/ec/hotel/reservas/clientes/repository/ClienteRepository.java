package ec.hotel.reservas.clientes.repository;

import ec.hotel.reservas.clientes.model.Cliente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    boolean existsByTipoDocumentoIgnoreCaseAndNumeroDocumento(
            String tipoDocumento,
            String numeroDocumento
    );

    boolean existsByTipoDocumentoIgnoreCaseAndNumeroDocumentoAndIdNot(
            String tipoDocumento,
            String numeroDocumento,
            Long id
    );

    @Query("""
            SELECT c FROM Cliente c
            WHERE LOWER(c.numeroDocumento) LIKE CONCAT('%', :filtro, '%')
               OR LOWER(c.nombres) LIKE CONCAT('%', :filtro, '%')
               OR LOWER(c.apellidos) LIKE CONCAT('%', :filtro, '%')
               OR LOWER(CONCAT(c.nombres, ' ', c.apellidos)) LIKE CONCAT('%', :filtro, '%')
            """)
    Page<Cliente> buscarPorFiltro(@Param("filtro") String filtro, Pageable pageable);
}