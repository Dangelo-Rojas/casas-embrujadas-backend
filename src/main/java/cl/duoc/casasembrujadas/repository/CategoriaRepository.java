package cl.duoc.casasembrujadas.repository;

import cl.duoc.casasembrujadas.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    Optional<Categoria> findByNombre(String nombre);

    // no permitir dos categorías con el mismo nombre (sin importar mayúsculas)
    boolean existsByNombreIgnoreCase(String nombre);

    List<Categoria> findAllByOrderByNombreAsc();
}
