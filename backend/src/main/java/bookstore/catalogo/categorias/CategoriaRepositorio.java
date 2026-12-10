package bookstore.catalogo.categorias;

import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** Lecturas de categorías. El orden por nombre usa {@code COLLATE "C"}, como Derby en el legacy (R5). */
interface CategoriaRepositorio extends Repository<Categoria, Long> {

    @Query(value = """
            select * from categoria order by nombre collate "C", id""", nativeQuery = true)
    List<Categoria> todasPorNombre();

    @Query(value = """
            select c.* from categoria c
            join categoria_relacionada r on r.relacionada_id = c.id
            where r.categoria_id = :id
            order by c.nombre collate "C", c.id""", nativeQuery = true)
    List<Categoria> relacionadas(@Param("id") long id);
}
