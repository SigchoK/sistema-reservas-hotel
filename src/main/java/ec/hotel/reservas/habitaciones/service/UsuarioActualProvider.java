package ec.hotel.reservas.habitaciones.service;

import ec.hotel.reservas.configuracion.model.Usuario;

/** Resuelve el usuario responsable de una operación para registrarlo en el historial. */
public interface UsuarioActualProvider {

    Usuario obtenerUsuarioActual();
}
