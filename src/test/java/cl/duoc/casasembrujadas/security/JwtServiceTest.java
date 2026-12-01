package cl.duoc.casasembrujadas.security;

import cl.duoc.casasembrujadas.model.Rol;
import cl.duoc.casasembrujadas.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Generación, verificación y expiración de tokens JWT
class JwtServiceTest {

    static final String SECRETO = "uOoyBzf3bHPJjAMHUW6rBDrUT22XMiGSjRL2OvffqIn9JMK1oGJSoCWGvZVX2uq9";
    final JwtService jwt = new JwtService(SECRETO, 1_800_000, 604_800_000);

    private Usuario admin() {
        Usuario u = new Usuario();
        u.setId(1L);
        u.setNombre("Administrador");
        u.setCorreo("admin@duoc.cl");
        u.setRol(Rol.ADMIN);
        return u;
    }

    @Test
    @DisplayName("El token lleva correo, id, rol y tipo")
    void generaYValidaToken() {
        Claims c = jwt.validar(jwt.generarTokenAcceso(admin()));

        assertThat(c.getSubject()).isEqualTo("admin@duoc.cl");
        assertThat(c.get("rol")).isEqualTo("ADMIN");
        assertThat(c.get("tipo")).isEqualTo(JwtService.TIPO_ACCESO);
        assertThat(jwt.aUsuario(c).id()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Un token modificado se rechaza porque la firma ya no calza")
    void rechazaTokenAlterado() {
        String token = jwt.generarTokenAcceso(admin());
        String alterado = token.substring(0, token.length() - 3) + (token.endsWith("aaa") ? "bbb" : "aaa");

        assertThatThrownBy(() -> jwt.validar(alterado)).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Un token firmado con otra clave se rechaza")
    void rechazaTokenDeOtraClave() {
        JwtService otro = new JwtService("Q2xhdmVEaXN0aW50YVBhcmFQcm9iYXJRdWVFbFRva2VuU2VhUmVjaGF6YWRvMTIzNA==", 1_800_000, 604_800_000);

        assertThatThrownBy(() -> jwt.validar(otro.generarTokenAcceso(admin()))).isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Un token vencido se rechaza")
    void rechazaTokenVencido() {
        JwtService vencido = new JwtService(SECRETO, -1000, -1000);

        assertThatThrownBy(() -> jwt.validar(vencido.generarTokenAcceso(admin()))).isInstanceOf(ExpiredJwtException.class);
    }
}
