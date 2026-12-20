package ec.hotel.reservas.compartido.security;

import ec.hotel.reservas.configuracion.model.Permiso;
import ec.hotel.reservas.configuracion.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Service
public class JwtService {

    private final SecretKey claveFirma;
    private final long expiracionSegundos;
    private final Clock clock;

    public JwtService(
            @Value("${app.security.jwt.secret:sistema-reservas-hotel-jwt-secret-key-2026-ups-grupo1-segura}") String secret,
            @Value("${app.security.jwt.expiration-seconds:3600}") long expiracionSegundos,
            Clock clock) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("La clave secreta JWT debe tener al menos 32 caracteres");
        }
        this.claveFirma = Keys.hmacShaKeyFor(keyBytes);
        this.expiracionSegundos = expiracionSegundos;
        this.clock = clock;
    }

    public String generarToken(Usuario usuario) {
        Instant ahora = clock.instant();
        Instant expiracion = ahora.plusSeconds(expiracionSegundos);

        List<String> permisos = usuario.getPerfil().getPermisos().stream()
                .map(Permiso::getCodigo)
                .sorted()
                .toList();

        return Jwts.builder()
                .subject(usuario.getNombreUsuario())
                .claim("uid", usuario.getId())
                .claim("perfil", usuario.getPerfil().getNombre())
                .claim("permisos", permisos)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(expiracion))
                .signWith(claveFirma)
                .compact();
    }

    public String extraerNombreUsuario(String token) {
        return extraerClaims(token).getSubject();
    }

    public Claims extraerClaims(String token) {
        return Jwts.parser()
                .verifyWith(claveFirma)
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getExpiracionSegundos() {
        return expiracionSegundos;
    }
}