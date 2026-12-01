package cl.duoc.casasembrujadas.service;

import cl.duoc.casasembrujadas.exception.ReglaNegocioException;
import cl.duoc.casasembrujadas.model.Rol;
import cl.duoc.casasembrujadas.model.Usuario;
import cl.duoc.casasembrujadas.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock UsuarioRepository usuarioRepository;
    @InjectMocks UsuarioService usuarioService;

    @Test
    @DisplayName("El admin puede convertir a un cliente en VENDEDOR")
    void cambiaRolAVendedor() {
        Usuario u = new Usuario();
        u.setId(5L);
        u.setRol(Rol.CLIENTE);
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(u));
        when(usuarioRepository.save(u)).thenReturn(u);

        assertThat(usuarioService.cambiarRol(5L, Rol.VENDEDOR, 1L).getRol()).isEqualTo(Rol.VENDEDOR);
    }

    @Test
    @DisplayName("Un admin no puede cambiar su propio rol ni eliminarse")
    void adminNoSeModificaASiMismo() {
        assertThatThrownBy(() -> usuarioService.cambiarRol(1L, Rol.CLIENTE, 1L)).isInstanceOf(ReglaNegocioException.class);
        assertThatThrownBy(() -> usuarioService.eliminar(1L, 1L)).isInstanceOf(ReglaNegocioException.class);
        verify(usuarioRepository, never()).save(any());
        verify(usuarioRepository, never()).delete(any());
    }
}
