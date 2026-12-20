package ec.hotel.reservas.configuracion.service;

import ec.hotel.reservas.configuracion.model.*;
import ec.hotel.reservas.configuracion.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Component
@RequiredArgsConstructor
public class ConfiguracionDataInitializer implements CommandLineRunner {

    private final PermisoRepository permisoRepository;
    private final PerfilRepository perfilRepository;
    private final UsuarioRepository usuarioRepository;
    private final ParametroSistemaRepository parametroSistemaRepository;
    private final CuentaContableRepository cuentaContableRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        Map<String, Permiso> permisos = inicializarPermisos();
        Perfil perfilAdmin = inicializarPerfiles(permisos);
        inicializarUsuarioAdmin(perfilAdmin);
        inicializarParametros();
        inicializarPlanDeCuentas();
    }

    private Map<String, Permiso> inicializarPermisos() {
        List<String> codigos = List.of(
                "USUARIO_GESTIONAR",
                "PERFIL_GESTIONAR",
                "PARAMETRO_GESTIONAR",
                "CUENTA_CONTABLE_GESTIONAR",
                "CLIENTE_CONSULTAR",
                "CLIENTE_GESTIONAR",
                "HABITACION_CONSULTAR",
                "HABITACION_GESTIONAR",
                "RESERVA_CONSULTAR",
                "RESERVA_REGISTRAR",
                "RESERVA_GESTIONAR",
                "FACTURA_CONSULTAR",
                "FACTURA_EMITIR",
                "PAGO_REGISTRAR",
                "FINANZA_CONSULTAR",
                "EGRESO_REGISTRAR",
                "REPORTE_CONSULTAR"
        );

        Map<String, Permiso> mapa = new LinkedHashMap<>();
        for (String codigo : codigos) {
            Permiso permiso = permisoRepository.findByCodigo(codigo)
                    .orElseGet(() -> permisoRepository.save(Permiso.builder().codigo(codigo).build()));
            mapa.put(codigo, permiso);
        }
        return mapa;
    }

    private Perfil inicializarPerfiles(Map<String, Permiso> permisos) {
        Perfil admin = crearPerfilSiNoExiste("ADMIN", new HashSet<>(permisos.values()));

        crearPerfilSiNoExiste("RECEPCION", Set.of(
                permisos.get("CLIENTE_CONSULTAR"),
                permisos.get("CLIENTE_GESTIONAR"),
                permisos.get("HABITACION_CONSULTAR"),
                permisos.get("RESERVA_CONSULTAR"),
                permisos.get("RESERVA_REGISTRAR"),
                permisos.get("RESERVA_GESTIONAR")
        ));

        crearPerfilSiNoExiste("CONTABILIDAD", Set.of(
                permisos.get("CUENTA_CONTABLE_GESTIONAR"),
                permisos.get("FACTURA_CONSULTAR"),
                permisos.get("FACTURA_EMITIR"),
                permisos.get("PAGO_REGISTRAR"),
                permisos.get("FINANZA_CONSULTAR"),
                permisos.get("EGRESO_REGISTRAR"),
                permisos.get("REPORTE_CONSULTAR")
        ));

        return admin;
    }

    private Perfil crearPerfilSiNoExiste(String nombre, Set<Permiso> permisosAsignados) {
        return perfilRepository.findByNombreIgnoreCase(nombre)
                .orElseGet(() -> perfilRepository.save(
                        Perfil.builder()
                                .nombre(nombre)
                                .permisos(new HashSet<>(permisosAsignados))
                                .build()
                ));
    }

    private void inicializarUsuarioAdmin(Perfil perfilAdmin) {
        if (!usuarioRepository.existsByNombreUsuario("admin")) {
            Usuario admin = Usuario.builder()
                    .perfil(perfilAdmin)
                    .nombres("Administrador")
                    .apellidos("Sistema")
                    .nombreUsuario("admin")
                    .passwordHash(passwordEncoder.encode("Admin123*"))
                    .activo(true)
                    .build();
            usuarioRepository.save(admin);
        }
    }

    private void inicializarParametros() {
        Map<String, String> parametrosBase = new LinkedHashMap<>();
        parametrosBase.put("IVA_PORCENTAJE", "15");
        parametrosBase.put("MONEDA", "USD");
        parametrosBase.put("NOMBRE_HOTEL", "Sistema de Reservas de Hoteles");
        parametrosBase.put("HORA_CHECKIN", "15:00");
        parametrosBase.put("HORA_CHECKOUT", "12:00");

        parametrosBase.forEach((clave, valor) -> {
            if (!parametroSistemaRepository.existsById(clave)) {
                parametroSistemaRepository.save(
                        ParametroSistema.builder().clave(clave).valor(valor).build()
                );
            }
        });
    }

    private void inicializarPlanDeCuentas() {
        CuentaContable activo = crearCuentaSiNoExiste("1", "Activo", TipoCuenta.ACTIVO, null);
        CuentaContable activoCorriente = crearCuentaSiNoExiste("1.1", "Activo Corriente", TipoCuenta.ACTIVO, activo);
        crearCuentaSiNoExiste("1.1.01", "Caja", TipoCuenta.ACTIVO, activoCorriente);
        crearCuentaSiNoExiste("1.1.02", "Bancos", TipoCuenta.ACTIVO, activoCorriente);

        CuentaContable ingresos = crearCuentaSiNoExiste("4", "Ingresos", TipoCuenta.INGRESO, null);
        crearCuentaSiNoExiste("4.1.01", "Ingresos por Hospedaje", TipoCuenta.INGRESO, ingresos);

        CuentaContable gastos = crearCuentaSiNoExiste("5", "Gastos", TipoCuenta.GASTO, null);
        crearCuentaSiNoExiste("5.1.01", "Gastos Operativos y Mantenimiento", TipoCuenta.GASTO, gastos);
    }

    private CuentaContable crearCuentaSiNoExiste(String codigo, String nombre, TipoCuenta tipo, CuentaContable padre) {
        return cuentaContableRepository.findByCodigo(codigo)
                .orElseGet(() -> cuentaContableRepository.save(
                        CuentaContable.builder()
                                .codigo(codigo)
                                .nombre(nombre)
                                .tipo(tipo)
                                .cuentaPadre(padre)
                                .activa(true)
                                .build()
                ));
    }
}