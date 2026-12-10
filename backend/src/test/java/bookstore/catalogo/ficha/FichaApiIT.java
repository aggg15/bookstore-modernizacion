package bookstore.catalogo.ficha;

import bookstore.ContenedoresPrueba;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Base de las pruebas de la ficha (002): PostgreSQL 18 con los datos migrados y MockMvc. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ContenedoresPrueba.class)
@Transactional
abstract class FichaApiIT {

    @Autowired protected MockMvc mvc;
    @Autowired protected JdbcTemplate jdbc;

    /** Libro de prueba sin comentarios ni reseñas (precio 10.00, sin descuento). */
    protected long crearLibro(String isbn) {
        return jdbc.queryForObject("""
                insert into libro (isbn, titulo, precio_lista, descuento) values (?, 'Libro de prueba', 10.00, 0)
                returning id""", Long.class, isbn);
    }

    /** Comentario con fecha fija: {@code minuto} ordena los de prueba. */
    protected void comentar(long libroId, String texto, int minuto) {
        jdbc.update("insert into comentario (libro_id, texto, creado_en) values (?, ?, ?::timestamptz)",
                libroId, texto, "2026-12-01T10:%02d:00Z".formatted(minuto));
    }

    protected void resenar(long libroId, String texto, int dia) {
        jdbc.update("insert into resena_editorial (libro_id, revisor, texto, creada_en) values (?, 'Revisor', ?, ?::timestamptz)",
                libroId, texto, "2026-11-%02dT10:00:00Z".formatted(dia));
    }
}
