package bookstore.catalogo.ficha.persistencia;

import bookstore.catalogo.ficha.dto.ComentarioDto;
import java.time.OffsetDateTime;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Las dos únicas escrituras del catálogo (002, historia 3, T026): un comentario nuevo y el voto de un
 * usuario. Libros, categorías y reseñas siguen siendo de solo lectura (RULE-017, RULE-018), y los
 * comentarios no se editan ni se borran (FR-021).
 */
@Repository
public class FichaEscrituras {

    private final JdbcClient jdbc;

    FichaEscrituras(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Guarda el comentario con la fecha del servidor y su autor, que no se publica (RULE-012, FR-018). */
    public ComentarioDto comentar(long libroId, long autorId, String texto) {
        return jdbc.sql("""
                insert into comentario (libro_id, texto, creado_en, autor_id) values (?, ?, now(), ?)
                returning id, texto, creado_en""")
                .params(libroId, texto, autorId)
                .query((rs, n) -> new ComentarioDto(rs.getLong("id"), rs.getString("texto"),
                        rs.getObject("creado_en", OffsetDateTime.class).toInstant()))
                .single();
    }

    /** Un voto por usuario y libro: uno nuevo sustituye al anterior (RULE-006, FR-020). */
    public void votar(long libroId, long usuarioId, int valor) {
        jdbc.sql("""
                insert into valoracion (libro_id, usuario_id, valor) values (?, ?, ?)
                on conflict (libro_id, usuario_id) do update set valor = excluded.valor, actualizada_en = now()""")
                .params(libroId, usuarioId, valor)
                .update();
    }
}
