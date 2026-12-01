package cl.duoc.casasembrujadas.service;

import cl.duoc.casasembrujadas.exception.ReglaNegocioException;
import cl.duoc.casasembrujadas.model.Categoria;
import cl.duoc.casasembrujadas.repository.CategoriaRepository;
import cl.duoc.casasembrujadas.repository.PropiedadRepository;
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
class CategoriaServiceTest {

    @Mock CategoriaRepository categoriaRepository;
    @Mock PropiedadRepository propiedadRepository;
    @InjectMocks CategoriaService categoriaService;

    @Test
    @DisplayName("Crea una categoría nueva sin espacios sobrantes")
    void creaCategoria() {
        when(categoriaRepository.existsByNombreIgnoreCase("Faros")).thenReturn(false);
        when(categoriaRepository.save(any(Categoria.class))).thenAnswer(i -> i.getArgument(0));

        Categoria c = categoriaService.crear(new Categoria("  Faros ", "Junto al mar"));

        assertThat(c.getNombre()).isEqualTo("Faros");
        assertThat(c.getId()).isNull();
    }

    @Test
    @DisplayName("No se repiten nombres de categoría")
    void rechazaNombreRepetido() {
        when(categoriaRepository.existsByNombreIgnoreCase("Faros")).thenReturn(true);

        assertThatThrownBy(() -> categoriaService.crear(new Categoria("Faros", null)))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    @DisplayName("No se elimina una categoría que todavía tiene propiedades")
    void noEliminaCategoriaConPropiedades() {
        Categoria faros = new Categoria("Faros", null);
        faros.setId(3L);
        when(categoriaRepository.findById(3L)).thenReturn(Optional.of(faros));
        when(propiedadRepository.existsByCategoriaId(3L)).thenReturn(true);

        assertThatThrownBy(() -> categoriaService.eliminar(3L)).isInstanceOf(ReglaNegocioException.class);
        verify(categoriaRepository, never()).delete(any());
    }
}
