package ec.hotel.reservas.compartido.security;

public interface AuthService {

    LoginResponse login(LoginRequest request);
}