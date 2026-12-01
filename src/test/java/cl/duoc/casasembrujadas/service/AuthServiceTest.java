package cl.duoc.casasembrujadas.service;

import cl.duoc.casasembrujadas.dto.AuthResponse;
import cl.duoc.casasembrujadas.dto.LoginRequest;
import cl.duoc.casasembrujadas.dto.RegistroRequest;
import cl.duoc.casasembrujadas.exception.CredencialesInvalidasException;
import cl.duoc.casasembrujadas.exception.ReglaNegocioException;
import cl.duoc.casasembrujadas.model.Comuna;
import cl.duoc.casasembrujadas.model.Rol;
import cl.duoc.casasembrujadas.model.Usuario;
import cl.duoc.casasembrujadas.repository.ComunaRepository;
import cl.duoc.casasembrujadas.repository.UsuarioRepository;
import cl.duoc.casasembrujadas.security.JwtService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Registro, login y renovación de tokens, con BCrypt y JwtService reales y repositorios simulados
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    static final String SECRETO = "uOoyBzf3bHPJjAMHUW6rBDrUT22XMiGSjRL2OvffqIn9JMK1oGJSoCWGvZVX2uq9";

    @Mock UsuarioRepository usuarioRepository;
    @Mock ComunaRepository comunaRepository;
    BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    JwtService jwtService = new JwtService(SECRETO, 1_800_000, 604_800_000);
    AuthService authService;

    @BeforeEach
    void preparar() {
        authService = new AuthService(usuarioRepository, comunaRepository, encoder, jwtService);
    }

    private Usuario usuario(String correo, String clave, Rol rol) {
        Usuario u = new Usuario();
        u.setId(1L);
        u.setNombre("Prueba");
        u.setCorreo(correo);
        u.setContrasenaHash(encoder.encode(clave));
        u.setRol(rol);
        return u;
    }

    @Test
    @DisplayName("Quien se registra queda como CLIENTE y su contraseña se guarda con hash")
    void registroCreaClienteConHash() {
        when(usuarioRepository.existsByCorreo("nuevo@gmail.com")).thenReturn(false);
        when(comunaRepository.findById(1L)).thenReturn(Optional.of(new Comuna()));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(i -> {
            Usuario u = i.getArgument(0);
            u.setId(10L);
            return u;
        });

        AuthResponse r = authService.registrar(new RegistroRequest("Nuevo", " Nuevo@Gmail.com ", "clave1", 1L));

        assertThat(r.usuario().getRol()).isEqualTo(Rol.CLIENTE);
        assertThat(r.usuario().getCorreo()).isEqualTo("nuevo@gmail.com");
        assertThat(r.usuario().getContrasenaHash()).isNotEqualTo("clave1");
        assertThat(encoder.matches("clave1", r.usuario().getContrasenaHash())).isTrue();
        assertThat(r.token()).isNotBlank();
        assertThat(r.refreshToken()).isNotBlank();
    }

    @Test
    @DisplayName("No se permiten dos cuentas con el mismo correo")
    void registroRechazaCorreoRepetido() {
        when(usuarioRepository.existsByCorreo("cliente@gmail.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.registrar(new RegistroRequest("X", "cliente@gmail.com", "1234", 1L)))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    @DisplayName("Login correcto entrega un token con el rol del usuario")
    void loginCorrectoEntregaToken() {
        when(usuarioRepository.findByCorreo("vendedor@duoc.cl"))
                .thenReturn(Optional.of(usuario("vendedor@duoc.cl", "vendedor123", Rol.VENDEDOR)));

        AuthResponse r = authService.login(new LoginRequest("vendedor@duoc.cl", "vendedor123"));
        Claims claims = jwtService.validar(r.token());

        assertThat(claims.get("rol")).isEqualTo("VENDEDOR");
        assertThat(claims.get("tipo")).isEqualTo(JwtService.TIPO_ACCESO);
    }

    @Test
    @DisplayName("Contraseña incorrecta y correo inexistente dan el mismo error")
    void loginIncorrectoNoRevelaSiElCorreoExiste() {
        when(usuarioRepository.findByCorreo("admin@duoc.cl"))
                .thenReturn(Optional.of(usuario("admin@duoc.cl", "admin123", Rol.ADMIN)));
        when(usuarioRepository.findByCorreo("nadie@duoc.cl")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("admin@duoc.cl", "mala")))
                .isInstanceOf(CredencialesInvalidasException.class)
                .hasMessage("Correo o contraseña incorrectos");
        assertThatThrownBy(() -> authService.login(new LoginRequest("nadie@duoc.cl", "mala")))
                .isInstanceOf(CredencialesInvalidasException.class)
                .hasMessage("Correo o contraseña incorrectos");
    }

    @Test
    @DisplayName("El refresh token renueva la sesión; un token de acceso no sirve para renovar")
    void renovacionSoloConRefreshToken() {
        Usuario cliente = usuario("cliente@gmail.com", "cliente123", Rol.CLIENTE);
        when(usuarioRepository.findByCorreo("cliente@gmail.com")).thenReturn(Optional.of(cliente));

        AuthResponse renovado = authService.refrescar(jwtService.generarTokenRefresco(cliente));
        assertThat(renovado.token()).isNotBlank();

        String tokenAcceso = jwtService.generarTokenAcceso(cliente);
        assertThatThrownBy(() -> authService.refrescar(tokenAcceso))
                .isInstanceOf(CredencialesInvalidasException.class);
    }
}
