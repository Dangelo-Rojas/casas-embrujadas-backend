package cl.duoc.casasembrujadas.service;

import cl.duoc.casasembrujadas.exception.RecursoNoEncontradoException;
import cl.duoc.casasembrujadas.exception.ReglaNegocioException;
import cl.duoc.casasembrujadas.model.Categoria;
import cl.duoc.casasembrujadas.model.Propiedad;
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
class PropiedadServiceTest {

    @Mock PropiedadRepository propiedadRepository;
    @Mock CategoriaRepository categoriaRepository;
    @InjectMocks PropiedadService propiedadService;

    private Propiedad nueva(String slug) {
        Propiedad p = new Propiedad();
        p.setSlug(slug);
        p.setNombre("Nueva");
        p.setPrecio(1000L);
        p.setImagenGrande("/img/grande.jpg");
        return p;
    }

    @Test
    @DisplayName("Al crear, se asigna la categoría real y se completa la galería")
    void creaConCategoriaYGaleria() {
        Categoria faros = new Categoria("Faros", null);
        faros.setId(3L);
        Propiedad p = nueva("faro-nuevo");
        Categoria soloId = new Categoria();
        soloId.setId(3L);
        p.setCategoria(soloId);
        when(propiedadRepository.existsBySlug("faro-nuevo")).thenReturn(false);
        when(categoriaRepository.findById(3L)).thenReturn(Optional.of(faros));
        when(propiedadRepository.save(any(Propiedad.class))).thenAnswer(i -> i.getArgument(0));

        Propiedad creada = propiedadService.crear(p);

        assertThat(creada.getCategoria()).isSameAs(faros);
        assertThat(creada.getImagenes()).containsExactly("/img/grande.jpg");
    }

    @Test
    @DisplayName("No se permiten dos propiedades con el mismo slug")
    void rechazaSlugRepetido() {
        when(propiedadRepository.existsBySlug("faro-ahogado")).thenReturn(true);

        assertThatThrownBy(() -> propiedadService.crear(nueva("faro-ahogado"))).isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    @DisplayName("Una categoría inexistente responde 404")
    void rechazaCategoriaInexistente() {
        Propiedad p = nueva("otra");
        Categoria soloId = new Categoria();
        soloId.setId(99L);
        p.setCategoria(soloId);
        when(propiedadRepository.existsBySlug("otra")).thenReturn(false);
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> propiedadService.crear(p)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("El catálogo público no muestra propiedades desactivadas")
    void slugDeshabilitadoNoSeMuestra() {
        Propiedad oculta = nueva("oculta");
        oculta.setActiva(false);
        when(propiedadRepository.findBySlug("oculta")).thenReturn(Optional.of(oculta));

        assertThatThrownBy(() -> propiedadService.buscarActivaPorSlug("oculta"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }
}
