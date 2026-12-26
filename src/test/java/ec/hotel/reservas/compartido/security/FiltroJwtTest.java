package ec.hotel.reservas.compartido.security;

import io.jsonwebtoken.MalformedJwtException;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FiltroJwtTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private CustomUserDetailsService userDetailsService;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private FiltroJwt filtroJwt;

    @BeforeEach
    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("continúa la cadena sin autenticar cuando falta la cabecera Authorization")
    void sinCabeceraAuthorization() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filtroJwt.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(jwtService, userDetailsService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("continúa sin autenticar cuando la cabecera no usa el prefijo Bearer")
    void cabeceraSinPrefijoBearer() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Basic dXN1YXJpbzpjbGF2ZQ==");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filtroJwt.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(jwtService, userDetailsService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("continúa sin autenticar cuando el token Bearer está vacío")
    void tokenBearerVacio() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer    ");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filtroJwt.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(jwtService, userDetailsService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("autentica en SecurityContextHolder cuando el token es válido y la cuenta está activa")
    void tokenValidoUsuarioActivoAutentica() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-valido");
        MockHttpServletResponse response = new MockHttpServletResponse();

        UserDetails detalles = User.withUsername("admin")
                .password("hash")
                .authorities("USUARIO_GESTIONAR", "REPORTE_CONSULTAR")
                .disabled(false)
                .build();

        when(jwtService.extraerNombreUsuario("token-valido")).thenReturn("admin");
        when(userDetailsService.loadUserByUsername("admin")).thenReturn(detalles);

        filtroJwt.doFilterInternal(request, response, filterChain);

        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getName()).isEqualTo("admin");
        assertThat(auth.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("USUARIO_GESTIONAR", "REPORTE_CONSULTAR");
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("no autentica si el usuario fue desactivado aunque el token siga vigente")
    void tokenValidoPeroUsuarioDesactivadoNoAutentica() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-usuario-inactivo");
        MockHttpServletResponse response = new MockHttpServletResponse();

        UserDetails detalles = User.withUsername("recepcion")
                .password("hash")
                .authorities("CLIENTE_CONSULTAR")
                .disabled(true)
                .build();

        when(jwtService.extraerNombreUsuario("token-usuario-inactivo")).thenReturn("recepcion");
        when(userDetailsService.loadUserByUsername("recepcion")).thenReturn(detalles);

        filtroJwt.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("limpia el contexto de seguridad cuando el token JWT es inválido")
    void tokenInvalidoLimpiaContexto() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-corrupto");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtService.extraerNombreUsuario("token-corrupto"))
                .thenThrow(new MalformedJwtException("Token mal formado"));

        filtroJwt.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("limpia el contexto de seguridad cuando el usuario del token no existe")
    void usuarioInexistenteLimpiaContexto() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-usuario-borrado");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtService.extraerNombreUsuario("token-usuario-borrado")).thenReturn("borrado");
        when(userDetailsService.loadUserByUsername("borrado"))
                .thenThrow(new UsernameNotFoundException("No existe"));

        filtroJwt.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }
}