package cl.duoc.casasembrujadas.service;

import cl.duoc.casasembrujadas.exception.RecursoNoEncontradoException;
import cl.duoc.casasembrujadas.exception.ReglaNegocioException;
import cl.duoc.casasembrujadas.model.Categoria;
import cl.duoc.casasembrujadas.repository.CategoriaRepository;
import cl.duoc.casasembrujadas.repository.PropiedadRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

// Lógica de negocio de las categorías de productos
@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final PropiedadRepository propiedadRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, PropiedadRepository propiedadRepository) {
        this.categoriaRepository = categoriaRepository;
        this.propiedadRepository = propiedadRepository;
    }

    public List<Categoria> listar() {
        return categoriaRepository.findAllByOrderByNombreAsc();
    }

    public Categoria buscarPorId(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la categoría con id " + id));
    }

    @Transactional
    public Categoria crear(Categoria datos) {
        String nombre = datos.getNombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ReglaNegocioException("Ya existe la categoría " + nombre);
        }
        datos.setId(null);
        datos.setNombre(nombre);
        return categoriaRepository.save(datos);
    }

    @Transactional
    public Categoria actualizar(Long id, Categoria datos) {
        Categoria actual = buscarPorId(id);
        String nombre = datos.getNombre().trim();
        // si cambia el nombre, el nuevo no puede estar usado por otra categoría
        if (!actual.getNombre().equalsIgnoreCase(nombre) && categoriaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ReglaNegocioException("Ya existe la categoría " + nombre);
        }
        actual.setNombre(nombre);
        actual.setDescripcion(datos.getDescripcion());
        return categoriaRepository.save(actual);
    }

    @Transactional
    public void eliminar(Long id) {
        Categoria categoria = buscarPorId(id);
        // regla: no se borra una categoría que todavía tiene propiedades (quedarían sin categoría)
        if (propiedadRepository.existsByCategoriaId(id)) {
            throw new ReglaNegocioException("La categoría " + categoria.getNombre()
                    + " tiene propiedades asociadas; muévelas a otra categoría antes de eliminarla");
        }
        categoriaRepository.delete(categoria);
    }
}
