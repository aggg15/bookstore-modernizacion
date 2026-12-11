package bookstore.comun.identidad;

import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Acceso a la tabla {@code usuario} (data-model.md). */
@Repository
class Usuarios {

    /** Lo que hace falta para comprobar una contraseña y el bloqueo (FR-011). */
    record Credencial(long id, String nombreUsuario, String contrasenaHash, int intentosFallidos,
            OffsetDateTime bloqueadoHasta) {}

    private final JdbcTemplate jdbc;

    Usuarios(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** La cuenta con su fila bloqueada, para que dos intentos a la vez cuenten los dos (FR-011). */
    Optional<Credencial> bloquear(String nombreUsuario) {
        return jdbc.query("""
                select id, nombre_usuario, contrasena_hash, intentos_fallidos, bloqueado_hasta
                from usuario where nombre_usuario = ? for update""",
                (rs, n) -> new Credencial(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getInt(4),
                        rs.getObject(5, OffsetDateTime.class)),
                nombreUsuario).stream().findFirst();
    }

    boolean bloqueada(long id) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "select bloqueado_hasta is not null and bloqueado_hasta > now() from usuario where id = ?",
                Boolean.class, id));
    }

    void acierto(long id) {
        jdbc.update("update usuario set intentos_fallidos = 0, bloqueado_hasta = null where id = ?", id);
    }

    /** Un fallo más; al llegar a {@code maximo}, bloquea la cuenta {@code minutos} y vuelve a contar. */
    void fallo(long id, int maximo, int minutos) {
        jdbc.update("""
                update usuario set
                  bloqueado_hasta = case when intentos_fallidos + 1 >= ? then now() + make_interval(mins => ?)
                                         else bloqueado_hasta end,
                  intentos_fallidos = case when intentos_fallidos + 1 >= ? then 0 else intentos_fallidos + 1 end
                where id = ?""", maximo, minutos, maximo, id);
    }

    Optional<String> resumen(String nombreUsuario) {
        return jdbc.queryForList("select contrasena_hash from usuario where nombre_usuario = ?", String.class,
                nombreUsuario).stream().findFirst();
    }

    void crear(String nombreUsuario, String resumen) {
        jdbc.update("insert into usuario (nombre_usuario, contrasena_hash) values (?, ?) on conflict do nothing",
                nombreUsuario, resumen);
    }

    void cambiarResumen(String nombreUsuario, String resumen) {
        jdbc.update("update usuario set contrasena_hash = ? where nombre_usuario = ?", resumen, nombreUsuario);
    }
}
