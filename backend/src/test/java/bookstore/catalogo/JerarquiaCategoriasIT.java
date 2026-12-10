package bookstore.catalogo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import bookstore.ContenedoresPrueba;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * P0 RULE-016 (Cambio intencionado, FR-014): la jerarquía tiene dos niveles y no admite ciclos. El
 * legacy no lo impedía (docs/memoria.md §2.3); aquí lo garantiza la base de datos.
 */
@SpringBootTest
@Import(ContenedoresPrueba.class)
@Transactional
@DisplayName("RULE-016 la base de datos impide un tercer nivel, una categoría padre de sí misma y los ciclos")
class JerarquiaCategoriasIT {

    @Autowired JdbcTemplate jdbc;

    @Test
    @DisplayName("RULE-016 no se puede crear un tercer nivel")
    void sinTercerNivel() {
        assertThatThrownBy(() -> jdbc.update("insert into categoria (nombre, padre_id) values ('Tercer nivel', 9)"))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    @DisplayName("RULE-016 una categoría no puede ser padre de sí misma")
    void noPadreDeSiMisma() {
        assertThatThrownBy(() -> jdbc.update("update categoria set padre_id = id where id = 9"))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    @DisplayName("RULE-016 no se puede formar el ciclo 1 → 9 → 1 del legacy")
    void sinCiclos() {
        assertThatThrownBy(() -> jdbc.update("update categoria set padre_id = 9 where id = 1"))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    @DisplayName("RULE-016 una raíz con hijas no puede pasar a tener padre")
    void raizConHijasSinPadre() {
        assertThatThrownBy(() -> jdbc.update("update categoria set padre_id = 2 where id = 1"))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    @DisplayName("RULE-016 se puede añadir una subcategoría a una raíz")
    void subcategoriaNueva() {
        int filas = jdbc.update("insert into categoria (nombre, padre_id) values ('Nueva', 1)");
        assertThat(filas).isEqualTo(1);
    }
}
