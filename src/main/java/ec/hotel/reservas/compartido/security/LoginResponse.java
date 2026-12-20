package ec.hotel.reservas.compartido.security;

public record LoginResponse(
        String token,
        String tipo,
        long expiraEn
) {
}