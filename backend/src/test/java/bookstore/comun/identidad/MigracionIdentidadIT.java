package bookstore.comun.identidad;

import static org.assertj.core.api.Assertions.assertThat;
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
 * V30 (004, data-model.md): usuario, sesión y a quién pertenece el carrito. Cada rechazo va en su propia
 * prueba, porque PostgreSQL aborta la transacción tras la primera sentencia fallida.
 */
@SpringBootTest
@Import(ContenedoresPrueba.class)
@Transactional
@DisplayName("004 · V30 · identidad mínima y dueño del carrito")
class MigracionIdentidadIT {

    @Autowired JdbcTemplate jdbc;
    long usuarioId;

    @BeforeEach
    void crearUsuario() {
        usuarioId = jdbc.queryForObject("""
                insert into usuario (nombre_usuario, contrasena_hash) values ('migracion-prueba', '{bcrypt}x')
                returning id""", Long.class);
    }

    @Test
    @DisplayName("FR-009 existen las tablas usuario y sesion, y la sesión se borra con su usuario")
    void tablas() {
        jdbc.update("insert into sesion (token_hash, usuario_id) values (?, ?)", "b".repeat(64), usuarioId);
        jdbc.update("delete from usuario where id = ?", usuarioId);
        assertThat(jdbc.queryForObject("select count(*) from sesion where token_hash = ?", Long.class,
                "b".repeat(64))).isZero();
    }

    @Test
    @DisplayName("RULE-019 un carrito es de un visitante o de una cuenta: no de los dos")
    void dosDuenos() {
        assertThatThrownBy(() -> jdbc.update(
                "insert into carrito (propietario_hash, usuario_id) values (?, ?)", "c".repeat(64), usuarioId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("RULE-019 un carrito es de un visitante o de una cuenta: no de ninguno")
    void ningunDueno() {
        assertThatThrownBy(() -> jdbc.update("insert into carrito (propietario_hash, usuario_id) values (null, null)"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("RULE-019 una cuenta tiene un solo carrito")
    void unCarritoPorCuenta() {
        jdbc.update("insert into carrito (usuario_id) values (?)", usuarioId);
        assertThatThrownBy(() -> jdbc.update("insert into carrito (usuario_id) values (?)", usuarioId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("D19 una valoración es de un usuario que existe")
    void valoracionDeUsuario() {
        assertThatThrownBy(() -> jdbc.update(
                "insert into valoracion (libro_id, usuario_id, valor) values (1, ?, 5)", usuarioId + 1000))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("D19 el autor de un comentario es un usuario que existe")
    void autorDeComentario() {
        assertThatThrownBy(() -> jdbc.update(
                "update comentario set autor_id = ? where id = (select min(id) from comentario)", usuarioId + 1000))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
