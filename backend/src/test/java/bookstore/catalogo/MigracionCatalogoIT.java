package bookstore.catalogo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import bookstore.ContenedoresPrueba;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import(ContenedoresPrueba.class)
@Transactional
class MigracionCatalogoIT {

    @Autowired JdbcTemplate jdbc;

    private long contar(String sql) {
        return jdbc.queryForObject(sql, Long.class);
    }

    @Test
    @DisplayName("FR-012 la migración carga el catálogo del legacy")
    void recuentos() {
        assertThat(contar("select count(*) from libro")).isEqualTo(60);
        assertThat(contar("select count(*) from categoria")).isEqualTo(14);
        assertThat(contar("select count(*) from categoria where padre_id is null")).isEqualTo(4);
        assertThat(contar("select count(*) from categoria_relacionada")).isEqualTo(23);
        assertThat(contar("select count(*) from autor")).isEqualTo(69);
        assertThat(contar("select count(*) from libro_autor")).isEqualTo(70);
        assertThat(contar("select count(*) from comentario")).isEqualTo(88);
        assertThat(contar("select count(*) from resena_editorial")).isEqualTo(60);
    }

    @Test
    @DisplayName("RULE-013 la migración quita los espacios de ISBN, títulos y nombres")
    void sinEspacios() {
        assertThat(contar("select count(*) from libro where isbn <> trim(isbn) or titulo <> trim(titulo)")).isZero();
        assertThat(contar("select count(*) from autor where nombre <> trim(nombre)")).isZero();
        assertThat(contar("select count(*) from categoria where nombre <> trim(nombre)")).isZero();
        assertThat(contar("select count(*) from libro where length(isbn) <> 10")).isZero();
    }

    @Test
    @DisplayName("RULE-028 la marca de destacado se migra")
    void destacados() {
        List<Long> ids = jdbc.queryForList("select id from libro where destacado order by id", Long.class);
        assertThat(ids).containsExactly(11L, 15L, 18L, 22L, 26L, 30L);
    }

    private static final String INSERTAR =
            "insert into libro (isbn, titulo, precio_lista, descuento) values (?, 'Prueba', ?, ?)";

    @Test
    @DisplayName("D07 el esquema rechaza un ISBN repetido")
    void isbnRepetido() {
        String isbnExistente = jdbc.queryForObject("select isbn from libro where id = 1", String.class);
        assertThatThrownBy(() -> jdbc.update(INSERTAR, isbnExistente, 10, 0))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("D07 el esquema rechaza un precio negativo")
    void precioNegativo() {
        assertThatThrownBy(() -> jdbc.update(INSERTAR, "0000000001", -5, 0))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("D07 el esquema rechaza un descuento fuera de 0–100")
    void descuentoFueraDeRango() {
        assertThatThrownBy(() -> jdbc.update(INSERTAR, "0000000002", 10, 101))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
