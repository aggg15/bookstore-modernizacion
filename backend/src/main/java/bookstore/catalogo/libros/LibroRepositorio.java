package bookstore.catalogo.libros;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** Lecturas de libros, siempre por {@code titulo COLLATE "C"} y después por id (RULE-031, R5). */
public interface LibroRepositorio extends Repository<Libro, Long> {

    /** Un libro por su id (lo usa la consulta para el carrito, 003). */
    Optional<Libro> findById(Long id);

    /** Los de la categoría y, si es raíz, los de sus subcategorías (FR-004, RULE-007). */
    @Query(value = """
            select l.* from libro l
            where l.categoria_id = :id
               or l.categoria_id in (select c.id from categoria c where c.padre_id = :id)
            order by l.titulo collate "C", l.id""",
            countQuery = """
            select count(*) from libro l
            where l.categoria_id = :id
               or l.categoria_id in (select c.id from categoria c where c.padre_id = :id)""",
            nativeQuery = true)
    Page<Libro> deCategoria(@Param("id") long categoriaId, Pageable pagina);

    @Query(value = """
            select * from libro where destacado order by titulo collate "C", id""", nativeQuery = true)
    List<Libro> destacados();

    /**
     * {@code patron} ya lleva escapados {@code \ % _} y los comodines exteriores (R4): busca en el título,
     * el ISBN y los nombres de los autores asociados, sin distinguir mayúsculas (RULE-027, FR-008).
     */
    @Query(value = """
            select l.* from libro l
            where lower(l.titulo) like lower(:patron) escape '\\'
               or lower(l.isbn) like lower(:patron) escape '\\'
               or exists (select 1 from libro_autor la join autor a on a.id = la.autor_id
                          where la.libro_id = l.id and lower(a.nombre) like lower(:patron) escape '\\')
            order by l.titulo collate "C", l.id""",
            countQuery = """
            select count(*) from libro l
            where lower(l.titulo) like lower(:patron) escape '\\'
               or lower(l.isbn) like lower(:patron) escape '\\'
               or exists (select 1 from libro_autor la join autor a on a.id = la.autor_id
                          where la.libro_id = l.id and lower(a.nombre) like lower(:patron) escape '\\')""",
            nativeQuery = true)
    Page<Libro> buscar(@Param("patron") String patron, Pageable pagina);
}
