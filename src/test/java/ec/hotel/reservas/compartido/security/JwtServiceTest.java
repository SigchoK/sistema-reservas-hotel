package ec.hotel.reservas.compartido.security;

import ec.hotel.reservas.configuracion.model.Perfil;
import ec.hotel.reservas.configuracion.model.Permiso;
import ec.hotel.reservas.configuracion.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "clave-secreta-de-prueba-con-mas-de-32-caracteres-2026";
    private static final Instant INSTANTE_BASE = Instant.parse("2026-12-20T10:00:00Z");

    private static Usuario usuarioEjemplo() {
        Perfil perfil = Perfil.builder()
                .id(1L)
                .nombre("ADMIN")
                .permisos(Set.of(
                        Permiso.builder().id(1L).codigo("USUARIO_GESTIONAR").build(),
                        Permiso.builder().id(2L).codigo("RESERVA_CONSULTAR").build()
                ))
                .build();
        return Usuario.builder()
                .id(10L)
                .nombreUsuario("admin")
                .perfil(perfil)
                .activo(true)
                .build();
    }

    @Test
    @DisplayName("genera un token válido con subject, perfil y permisos ordenados")
    void generaYExtraeClaims() {
        JwtService jwtService = new JwtService(SECRET, 3600, Clock.fixed(INSTANTE_BASE, ZoneOffset.UTC));

        String token = jwtService.generarToken(usuarioEjemplo());
        Claims claims = jwtService.extraerClaims(token);

        assertThat(jwtService.extraerNombreUsuario(token)).isEqualTo("admin");
        assertThat(claims.get("perfil", String.class)).isEqualTo("ADMIN");
        assertThat(claims.get("permisos", java.util.List.class))
                .containsExactly("RESERVA_CONSULTAR", "USUARIO_GESTIONAR");
    }

    @Test
    @DisplayName("rechaza un token expirado con ExpiredJwtException")
    void rechazaTokenExpirado() {
        JwtService emisor = new JwtService(SECRET, 60, Clock.fixed(INSTANTE_BASE, ZoneOffset.UTC));
        String token = emisor.generarToken(usuarioEjemplo());

        JwtService validadorFuturo = new JwtService(SECRET, 60,
                Clock.fixed(INSTANTE_BASE.plusSeconds(120), ZoneOffset.UTC));

        assertThatThrownBy(() -> validadorFuturo.extraerNombreUsuario(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    @DisplayName("rechaza un token firmado con otra clave")
    void rechazaFirmaInvalida() {
        JwtService emisor = new JwtService(SECRET, 3600, Clock.fixed(INSTANTE_BASE, ZoneOffset.UTC));
        String token = emisor.generarToken(usuarioEjemplo());

        JwtService otroValidador = new JwtService("otra-clave-secreta-diferente-de-mas-de-32-caracteres",
                3600, Clock.fixed(INSTANTE_BASE, ZoneOffset.UTC));

        assertThatThrownBy(() -> otroValidador.extraerNombreUsuario(token))
                .isInstanceOf(SignatureException.class);
    }

    @Test
    @DisplayName("rechaza una clave secreta menor a 32 bytes y expone la expiración configurada")
    void validaClaveSecretaYExpiracion() {
        assertThatThrownBy(() -> new JwtService("clave-corta", 3600, Clock.fixed(INSTANTE_BASE, ZoneOffset.UTC)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("32 caracteres");

        JwtService jwtService = new JwtService(SECRET, 7200, Clock.fixed(INSTANTE_BASE, ZoneOffset.UTC));
        assertThat(jwtService.getExpiracionSegundos()).isEqualTo(7200L);
    }
}