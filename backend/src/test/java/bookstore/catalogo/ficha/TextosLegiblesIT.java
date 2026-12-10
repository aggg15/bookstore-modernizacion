package bookstore.catalogo.ficha;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Cambio intencionado de 002 (V11): la semilla del legacy guarda saltos de línea como el texto «\n» y
 * algunos caracteres como códigos («\92s»), y el legacy los muestra así. La ficha muestra el texto
 * legible: saltos de línea reales y los caracteres que representan esos códigos.
 */
class TextosLegiblesIT extends FichaApiIT {

    private static final String RESTOS = "\\\\(n|[0-9A-F]{2})";

    @Test
    @DisplayName("FR-001 descripciones, comentarios y reseñas migrados no conservan «\\n» ni códigos «\\92»")
    void sinRestosDeEscapado() {
        assertThat(jdbc.queryForObject("""
                select count(*) from (
                    select descripcion as t from libro union all select texto from comentario
                    union all select texto from resena_editorial) x
                where t ~ ?""", Long.class, RESTOS)).isZero();
    }

    @Test
    @DisplayName("FR-001 los saltos de línea y los caracteres de la semilla se convierten en texto legible")
    void conversiones() {
        assertThat(jdbc.queryForObject("select count(*) from comentario where texto like '%' || chr(10) || '%'", Long.class))
                .isPositive();
        assertThat(jdbc.queryForObject("select count(*) from libro where descripcion like '%it’s nearly impossible%'", Long.class))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from libro where descripcion like '%Velásquez’s masterpiece%'", Long.class))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from libro where descripcion like '%present—indexed%'", Long.class))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("FR-001 la conversión no cambia títulos ni recuentos")
    void sinEfectosColaterales() {
        assertThat(jdbc.queryForObject("select count(*) from libro", Long.class)).isEqualTo(60);
        assertThat(jdbc.queryForObject("select count(*) from comentario", Long.class)).isEqualTo(88);
        assertThat(jdbc.queryForObject("select count(*) from resena_editorial", Long.class)).isEqualTo(60);
        assertThat(jdbc.queryForObject("select titulo from libro where id = 1", String.class))
                .isEqualTo("Materials, Structures, and Standards : All the Details Architects Need to Know But Can Never Find");
    }
}
