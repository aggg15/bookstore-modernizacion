package bookstore.catalogo.ficha;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import bookstore.ContenedoresPrueba;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** P0 RULE-014 (002 FR-008, T003): la base de datos rechaza libros inválidos (restricciones de V1, D07). */
@SpringBootTest
@Import(ContenedoresPrueba.class)
@Transactional
class RestriccionesLibroIT {

    private static final String ALTA = """
            insert into libro (isbn, titulo, precio_lista, descuento) values (?, 'Libro de prueba', ?, ?)""";

    @Autowired JdbcTemplate jdbc;

    @Test
    @DisplayName("RULE-014 un ISBN repetido se rechaza")
    void isbnRepetido() {
        assertThatThrownBy(() -> jdbc.update(ALTA, "1592531938", 10, 0))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("RULE-014 un precio de lista negativo (−5) se rechaza")
    void precioNegativo() {
        assertThatThrownBy(() -> jdbc.update(ALTA, "9999999991", -5, 0))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("RULE-014 un descuento fuera de 0–100 (120) se rechaza")
    void descuentoFueraDeRango() {
        assertThatThrownBy(() -> jdbc.update(ALTA, "9999999992", 10, 120))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("RULE-014 un libro sin título se rechaza")
    void sinTitulo() {
        assertThatThrownBy(() -> jdbc.update(
                "insert into libro (isbn, titulo, precio_lista, descuento) values ('9999999993', null, 10, 0)"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("RULE-014 un libro sin ISBN se rechaza")
    void sinIsbn() {
        assertThatThrownBy(() -> jdbc.update(
                "insert into libro (isbn, titulo, precio_lista, descuento) values (null, 'Sin ISBN', 10, 0)"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
