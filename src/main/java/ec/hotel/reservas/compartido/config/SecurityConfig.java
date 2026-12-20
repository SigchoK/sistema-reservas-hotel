package ec.hotel.reservas.compartido.config;

import ec.hotel.reservas.compartido.security.FiltroJwt;
import ec.hotel.reservas.compartido.security.JwtAccessDeniedHandler;
import ec.hotel.reservas.compartido.security.JwtAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final FiltroJwt filtroJwt;
    private final JwtAuthenticationEntryPoint authenticationEntryPoint;
    private final JwtAccessDeniedHandler accessDeniedHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .authorizeHttpRequests(auth -> auth
                        // Endpoints públicos
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()

                        // Módulo Configuración
                        .requestMatchers("/api/v1/usuarios/**").hasAuthority("USUARIO_GESTIONAR")
                        .requestMatchers("/api/v1/perfiles/**").hasAuthority("PERFIL_GESTIONAR")
                        .requestMatchers("/api/v1/parametros/**").hasAuthority("PARAMETRO_GESTIONAR")
                        .requestMatchers("/api/v1/cuentas/**").hasAuthority("CUENTA_CONTABLE_GESTIONAR")

                        // Módulo Clientes
                        .requestMatchers(HttpMethod.GET, "/api/v1/clientes/{id}/reservas")
                        .hasAnyAuthority("CLIENTE_CONSULTAR", "RESERVA_CONSULTAR")
                        .requestMatchers(HttpMethod.GET, "/api/v1/clientes/**").hasAuthority("CLIENTE_CONSULTAR")
                        .requestMatchers("/api/v1/clientes/**").hasAuthority("CLIENTE_GESTIONAR")

                        // Módulo Habitaciones
                        .requestMatchers(HttpMethod.GET, "/api/v1/habitaciones/**").hasAuthority("HABITACION_CONSULTAR")
                        .requestMatchers("/api/v1/habitaciones/**").hasAuthority("HABITACION_GESTIONAR")

                        // Módulo Reservas
                        .requestMatchers(HttpMethod.GET, "/api/v1/reservas/**").hasAuthority("RESERVA_CONSULTAR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/reservas", "/api/v1/reservas/pendientes")
                        .hasAuthority("RESERVA_REGISTRAR")
                        .requestMatchers("/api/v1/reservas/**").hasAuthority("RESERVA_GESTIONAR")

                        // Módulo Facturación
                        .requestMatchers(HttpMethod.GET, "/api/v1/facturas/**").hasAuthority("FACTURA_CONSULTAR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/facturas").hasAuthority("FACTURA_EMITIR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/facturas/{id}/pagos").hasAuthority("PAGO_REGISTRAR")

                        // Módulo Finanzas
                        .requestMatchers(HttpMethod.GET, "/api/v1/ingresos/**", "/api/v1/egresos/**")
                        .hasAuthority("FINANZA_CONSULTAR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/egresos").hasAuthority("EGRESO_REGISTRAR")

                        // Módulo Reportes (Issue #4)
                        .requestMatchers(HttpMethod.GET, "/api/v1/reportes/**").hasAuthority("REPORTE_CONSULTAR")

                        // Cualquier otra ruta requiere autenticación
                        .anyRequest().authenticated()
                )
                .addFilterBefore(filtroJwt, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}