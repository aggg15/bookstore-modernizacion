package bookstore.catalogo;

import bookstore.ContenedoresPrueba;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Base de las pruebas de la API del catálogo: PostgreSQL 18 con los datos migrados y MockMvc. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ContenedoresPrueba.class)
@Transactional
abstract class ApiCatalogoIT {

    @Autowired protected MockMvc mvc;
    @Autowired protected JdbcTemplate jdbc;

    /** Crea una categoría de prueba y devuelve su id. */
    protected long crearCategoria(String nombre, Long padreId) {
        return jdbc.queryForObject("insert into categoria (nombre, padre_id) values (?, ?) returning id",
                Long.class, nombre, padreId);
    }

    /** Crea un libro de prueba (precio 10.00, sin descuento) y devuelve su id. */
    protected long crearLibro(String isbn, String titulo, Long categoriaId, boolean destacado) {
        return jdbc.queryForObject("""
                insert into libro (isbn, titulo, precio_lista, descuento, destacado, categoria_id)
                values (?, ?, 10.00, 0, ?, ?) returning id""", Long.class, isbn, titulo, destacado, categoriaId);
    }
}
