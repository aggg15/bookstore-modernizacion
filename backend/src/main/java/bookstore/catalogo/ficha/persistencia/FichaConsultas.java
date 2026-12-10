package bookstore.catalogo.ficha.persistencia;

import bookstore.catalogo.api.Referencia;
import bookstore.catalogo.ficha.dto.ComentarioDto;
import bookstore.catalogo.ficha.dto.ResenaDto;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Lecturas de la ficha (002, T012 y T021) con SQL directo: solo se leen columnas, sin entidades que
 * puedan escribir (RULE-017). Autores por {@code nombre COLLATE "C"}, como en 001 (R5).
 */
@Repository
public class FichaConsultas {

    /** Fila de la tabla {@code libro} con lo que necesita la ficha. */
    public record LibroFila(
            long id, String isbn, String titulo, String descripcion, BigDecimal precioLista, BigDecimal descuento,
            String idioma, String paginas, String publicado, String portada, Referencia categoria) {}

    /** Media sin redondear a texto todavía (escala 1) y número de votos. */
    public record Votos(BigDecimal media, long votos) {}

    private final JdbcClient jdbc;

    FichaConsultas(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public boolean existe(long libroId) {
        return jdbc.sql("select exists (select 1 from libro where id = ?)").param(libroId).query(Boolean.class).single();
    }

    public Optional<LibroFila> libro(long libroId) {
        return jdbc.sql("""
                select l.id, l.isbn, l.titulo, l.descripcion, l.precio_lista, l.descuento, l.idioma, l.paginas,
                       l.publicado, l.portada, c.id as categoria_id, c.nombre as categoria_nombre
                from libro l left join categoria c on c.id = l.categoria_id
                where l.id = ?""")
                .param(libroId)
                .query((rs, n) -> new LibroFila(
                        rs.getLong("id"), rs.getString("isbn"), rs.getString("titulo"), rs.getString("descripcion"),
                        rs.getBigDecimal("precio_lista"), rs.getBigDecimal("descuento"), rs.getString("idioma"),
                        rs.getString("paginas"), rs.getString("publicado"), rs.getString("portada"),
                        rs.getObject("categoria_id") == null ? null
                                : new Referencia(rs.getLong("categoria_id"), rs.getString("categoria_nombre"))))
                .optional();
    }

    public List<Referencia> autores(long libroId) {
        return jdbc.sql("""
                select a.id, a.nombre from autor a join libro_autor la on la.autor_id = a.id
                where la.libro_id = ? order by a.nombre collate "C", a.id""")
                .param(libroId)
                .query((rs, n) -> new Referencia(rs.getLong("id"), rs.getString("nombre")))
                .list();
    }

    /** RULE-006: media de todos los votos con un decimal ({@code round(avg, 1)}) y su número. */
    public Votos votos(long libroId) {
        return jdbc.sql("select round(avg(valor), 1) as media, count(*) as votos from valoracion where libro_id = ?")
                .param(libroId)
                .query((rs, n) -> new Votos(rs.getBigDecimal("media"), rs.getLong("votos")))
                .single();
    }

    public long numComentarios(long libroId) {
        return jdbc.sql("select count(*) from comentario where libro_id = ?").param(libroId).query(Long.class).single();
    }

    public long numResenas(long libroId) {
        return jdbc.sql("select count(*) from resena_editorial where libro_id = ?").param(libroId).query(Long.class).single();
    }

    /** RULE-031: del más antiguo al más reciente; a igual fecha, por id. */
    public List<ComentarioDto> comentarios(long libroId, int pagina, int tamano) {
        return jdbc.sql("""
                select id, texto, creado_en from comentario where libro_id = ?
                order by creado_en, id limit ? offset ?""")
                .params(libroId, tamano, (long) pagina * tamano)
                .query((rs, n) -> new ComentarioDto(rs.getLong("id"), rs.getString("texto"), instante(rs, "creado_en")))
                .list();
    }

    /** RULE-031: de la más reciente a la más antigua; las que no tienen fecha, al final. */
    public List<ResenaDto> resenas(long libroId, int pagina, int tamano) {
        return jdbc.sql("""
                select id, revisor, texto, creada_en from resena_editorial where libro_id = ?
                order by creada_en desc nulls last, id desc limit ? offset ?""")
                .params(libroId, tamano, (long) pagina * tamano)
                .query((rs, n) -> new ResenaDto(
                        rs.getLong("id"), rs.getString("revisor"), rs.getString("texto"), instante(rs, "creada_en")))
                .list();
    }

    private static Instant instante(ResultSet rs, String columna) throws SQLException {
        OffsetDateTime valor = rs.getObject(columna, OffsetDateTime.class);
        return valor == null ? null : valor.toInstant();
    }
}
