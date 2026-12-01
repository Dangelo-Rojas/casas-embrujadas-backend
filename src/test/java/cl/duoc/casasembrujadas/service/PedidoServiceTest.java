package cl.duoc.casasembrujadas.service;

import cl.duoc.casasembrujadas.dto.ItemPedidoRequest;
import cl.duoc.casasembrujadas.dto.PedidoRequest;
import cl.duoc.casasembrujadas.exception.RecursoNoEncontradoException;
import cl.duoc.casasembrujadas.exception.ReglaNegocioException;
import cl.duoc.casasembrujadas.model.*;
import cl.duoc.casasembrujadas.repository.PedidoRepository;
import cl.duoc.casasembrujadas.repository.PropiedadRepository;
import cl.duoc.casasembrujadas.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Pruebas de la regla de negocio más importante: convertir el carrito en un pedido.
// Mockito reemplaza los repositorios por "dobles" para probar SOLO la lógica, sin base de datos
@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock PedidoRepository pedidoRepository;
    @Mock PropiedadRepository propiedadRepository;
    @Mock UsuarioRepository usuarioRepository;
    @InjectMocks PedidoService pedidoService;

    private Usuario cliente;

    @BeforeEach
    void preparar() {
        cliente = new Usuario();
        cliente.setId(2L);
        cliente.setCorreo("cliente@gmail.com");
        cliente.setRol(Rol.CLIENTE);
    }

    private Propiedad propiedad(String slug, long precio, boolean activa) {
        Propiedad p = new Propiedad();
        p.setSlug(slug);
        p.setNombre(slug);
        p.setPrecio(precio);
        p.setActiva(activa);
        return p;
    }

    private PedidoRequest carrito(ItemPedidoRequest... items) {
        return new PedidoRequest(List.of(items));
    }

    @Test
    @DisplayName("El total lo calcula el servidor con los precios de la base de datos")
    void calculaElTotalConPreciosDeLaBd() {
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(cliente));
        when(propiedadRepository.findBySlug("faro-ahogado")).thenReturn(Optional.of(propiedad("faro-ahogado", 99_900_000L, true)));
        when(propiedadRepository.findBySlug("cabana-bosque")).thenReturn(Optional.of(propiedad("cabana-bosque", 62_500_000L, true)));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(i -> i.getArgument(0));

        Pedido pedido = pedidoService.crear(2L, carrito(
                new ItemPedidoRequest("faro-ahogado", 2),
                new ItemPedidoRequest("cabana-bosque", 1)));

        assertThat(pedido.getTotal()).isEqualTo(2 * 99_900_000L + 62_500_000L);
        assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.PENDIENTE);
        assertThat(pedido.getUsuario()).isSameAs(cliente);
        assertThat(pedido.getDetalles()).hasSize(2);
    }

    @Test
    @DisplayName("Si el carrito repite una propiedad, se junta en una sola línea")
    void juntaLineasRepetidas() {
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(cliente));
        when(propiedadRepository.findBySlug("faro-ahogado")).thenReturn(Optional.of(propiedad("faro-ahogado", 100L, true)));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(i -> i.getArgument(0));

        Pedido pedido = pedidoService.crear(2L, carrito(
                new ItemPedidoRequest("faro-ahogado", 1),
                new ItemPedidoRequest("faro-ahogado", 2)));

        assertThat(pedido.getDetalles()).hasSize(1);
        assertThat(pedido.getDetalles().get(0).getCantidad()).isEqualTo(3);
        assertThat(pedido.getTotal()).isEqualTo(300L);
    }

    @Test
    @DisplayName("No se pueden pedir más de 3 unidades de la misma propiedad")
    void rechazaMasDeTresUnidades() {
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(cliente));
        when(propiedadRepository.findBySlug("faro-ahogado")).thenReturn(Optional.of(propiedad("faro-ahogado", 100L, true)));

        assertThatThrownBy(() -> pedidoService.crear(2L, carrito(
                new ItemPedidoRequest("faro-ahogado", 2),
                new ItemPedidoRequest("faro-ahogado", 2))))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Máximo 3");
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Una propiedad desactivada no se puede comprar")
    void rechazaPropiedadInactiva() {
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(cliente));
        when(propiedadRepository.findBySlug("casona-colonial")).thenReturn(Optional.of(propiedad("casona-colonial", 100L, false)));

        assertThatThrownBy(() -> pedidoService.crear(2L, carrito(new ItemPedidoRequest("casona-colonial", 1))))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("ya no está disponible");
    }

    @Test
    @DisplayName("Una propiedad que no existe responde 404")
    void rechazaPropiedadInexistente() {
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(cliente));
        when(propiedadRepository.findBySlug("no-existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pedidoService.crear(2L, carrito(new ItemPedidoRequest("no-existe", 1))))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("Un pedido cancelado ya no cambia de estado")
    void pedidoCanceladoNoSeModifica() {
        Pedido cancelado = new Pedido();
        cancelado.setEstado(EstadoPedido.CANCELADO);
        when(pedidoRepository.findById(7L)).thenReturn(Optional.of(cancelado));

        assertThatThrownBy(() -> pedidoService.cambiarEstado(7L, EstadoPedido.PAGADO))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    @DisplayName("Un pedido pendiente se puede marcar como pagado")
    void cambiaEstadoDePendienteAPagado() {
        Pedido pendiente = new Pedido();
        when(pedidoRepository.findById(5L)).thenReturn(Optional.of(pendiente));
        when(pedidoRepository.save(pendiente)).thenReturn(pendiente);

        assertThat(pedidoService.cambiarEstado(5L, EstadoPedido.PAGADO).getEstado()).isEqualTo(EstadoPedido.PAGADO);
    }
}
