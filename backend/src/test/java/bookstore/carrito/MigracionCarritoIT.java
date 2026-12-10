package bookstore.carrito;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import bookstore.ContenedoresPrueba;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * El esquema de V20 impide estados imposibles aunque falle el servicio (data-model.md). Cada rechazo va
 * en su propia prueba: PostgreSQL aborta la transacción tras la primera sentencia fallida.
 */
@SpringBootTest
@Import(ContenedoresPrueba.class)
@Transactional
@DisplayName("FR-003 FR-005 el esquema impide cantidades fuera de 1–99 y dos líneas del mismo libro")
class MigracionCarritoIT {

    private static final String HASH = "a".repeat(64);

    @Autowired JdbcTemplate jdbc;
    long carritoId;

    @BeforeEach
    void crearCarrito() {
        carritoId = jdbc.queryForObject(
                "insert into carrito (propietario_hash) values (?) returning id", Long.class, HASH);
    }

    private void insertarLinea(long libroId, String importe, int cantidad) {
        jdbc.update("""
                insert into linea_carrito (carrito_id, libro_id, titulo, importe_unitario, cantidad)
                values (?, ?, 'Libro', ?::numeric, ?)""", carritoId, libroId, importe, cantidad);
    }

    @Test
    @DisplayName("FR-003 cantidad 0 rechazada")
    void cantidadCero() {
        assertThatThrownBy(() -> insertarLinea(1, "26.67", 0)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("FR-003 cantidad 100 rechazada")
    void cantidadCien() {
        assertThatThrownBy(() -> insertarLinea(1, "26.67", 100)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("FR-005 una sola línea por libro")
    void dosLineasDelMismoLibro() {
        insertarLinea(1, "26.67", 1);
        assertThatThrownBy(() -> insertarLinea(1, "26.67", 2)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("RULE-019 un solo carrito por propietario")
    void dosCarritosDelMismoPropietario() {
        assertThatThrownBy(() -> jdbc.update("insert into carrito (propietario_hash) values (?)", HASH))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("RULE-026 importe unitario negativo rechazado")
    void importeNegativo() {
        assertThatThrownBy(() -> insertarLinea(1, "-1.00", 1)).isInstanceOf(DataIntegrityViolationException.class);
    }
}
