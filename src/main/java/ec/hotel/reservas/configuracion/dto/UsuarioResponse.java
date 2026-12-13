package ec.hotel.reservas.configuracion.dto;

public record UsuarioResponse(
        Long id,
        Long perfilId,
        String perfilNombre,
        String nombres,
        String apellidos,
        String nombreUsuario,
        Boolean activo
) {
}