package ec.hotel.reservas.habitaciones.model;

import ec.hotel.reservas.clientes.model.Cliente;
import ec.hotel.reservas.compartido.exception.BusinessException;
import ec.hotel.reservas.compartido.exception.ConflictException;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(
        name = "reserva",
        indexes = {
                @Index(name = "idx_reserva_disponibilidad",
                        columnList = "habitacion_id, estado, fecha_entrada, fecha_salida"),
                @Index(name = "idx_reserva_cliente", columnList = "cliente_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "habitacion_id", nullable = false)
    private Habitacion habitacion;

    @Column(name = "fecha_entrada", nullable = false)
    private LocalDate fechaEntrada;

    @Column(name = "fecha_salida", nullable = false)
    private LocalDate fechaSalida;

    @Column(name = "cantidad_huespedes", nullable = false)
    private Integer cantidadHuespedes;

    @Column(name = "tarifa_pactada", nullable = false, precision = 12, scale = 2)
    private BigDecimal tarifaPactada;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 30)
    private EstadoReserva estado;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @OneToMany(mappedBy = "reserva", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ReservaHuesped> huespedes = new ArrayList<>();

    public boolean esModificable() {
        return estado == EstadoReserva.PENDIENTE || estado == EstadoReserva.CONFIRMADA;
    }

    public void confirmar() {
        exigirEstado(EstadoReserva.PENDIENTE, "confirmar");
        this.estado = EstadoReserva.CONFIRMADA;
    }

    public void cancelar() {
        if (!esModificable()) {
            throw new ConflictException("No se puede cancelar una reserva en estado " + estado);
        }
        this.estado = EstadoReserva.CANCELADA;
    }

    /** Pasa a EN_CURSO: exige estado CONFIRMADA, fecha dentro de la estancia y huéspedes asociados. */
    public void registrarEntrada(OffsetDateTime momento) {
        exigirEstado(EstadoReserva.CONFIRMADA, "registrar la entrada de");
        LocalDate hoy = momento.toLocalDate();
        if (hoy.isBefore(fechaEntrada) || !hoy.isBefore(fechaSalida)) {
            throw new BusinessException("La entrada solo puede registrarse entre la fecha de entrada y el día anterior a la salida");
        }
        if (huespedes.isEmpty()) {
            throw new BusinessException("La reserva debe tener huéspedes asociados para registrar la entrada");
        }
        huespedes.forEach(h -> h.setIngresoReal(momento));
        this.estado = EstadoReserva.EN_CURSO;
    }

    public void registrarSalida(OffsetDateTime momento) {
        exigirEstado(EstadoReserva.EN_CURSO, "registrar la salida de");
        huespedes.forEach(h -> h.setSalidaReal(momento));
        this.estado = EstadoReserva.FINALIZADA;
    }

    /** Sincroniza los huéspedes: conserva los que siguen, elimina los ausentes y agrega los nuevos. */
    public void reemplazarHuespedes(Collection<Huesped> nuevos) {
        Set<Long> idsNuevos = nuevos.stream().map(Huesped::getId).collect(Collectors.toSet());
        huespedes.removeIf(rh -> !idsNuevos.contains(rh.getHuesped().getId()));

        Set<Long> idsActuales = huespedes.stream()
                .map(rh -> rh.getHuesped().getId())
                .collect(Collectors.toSet());
        nuevos.stream()
                .filter(h -> !idsActuales.contains(h.getId()))
                .forEach(h -> huespedes.add(new ReservaHuesped(this, h)));
    }

    private void exigirEstado(EstadoReserva esperado, String accion) {
        if (estado != esperado) {
            throw new ConflictException("No se puede " + accion + " una reserva en estado " + estado
                    + "; se requiere estado " + esperado);
        }
    }
}
