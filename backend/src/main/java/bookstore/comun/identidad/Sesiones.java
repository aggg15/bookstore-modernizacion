package bookstore.comun.identidad;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sesiones del cliente (004, research R3, D16): tabla {@code sesion} con el SHA-256 de la cookie
 * {@code SESION}. Caducan tras {@code bookstore.sesion.inactividad} sin uso (FR-009) y se borran al
 * cerrar sesión (R7).
 */
@Service
public class Sesiones {

    private final JdbcTemplate jdbc;
    private final CookieSesion cookie;
    private final Duration inactividad;

    Sesiones(JdbcTemplate jdbc, CookieSesion cookie,
            @Value("${bookstore.sesion.inactividad:PT30M}") Duration inactividad) {
        this.jdbc = jdbc;
        this.cookie = cookie;
        this.inactividad = inactividad;
    }

    /** El cliente de la petición en curso, si tiene sesión (lo pone {@link FiltroSesion}). */
    public Optional<Cliente> actual() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getPrincipal() instanceof Cliente c ? Optional.of(c) : Optional.empty();
    }

    /**
     * Abre una sesión nueva para el cliente (FR-012): borra la que tuviera este navegador, aunque fuera de
     * otra cuenta, y emite un token nuevo.
     */
    @Transactional
    public void iniciar(HttpServletRequest peticion, HttpServletResponse respuesta, Cliente cliente) {
        cookie.leer(peticion).ifPresent(anterior -> borrar(anterior));
        String token = cookie.nuevo();
        jdbc.update("insert into sesion (token_hash, usuario_id) values (?, ?)", CookieSesion.hash(token), cliente.id());
        cookie.escribir(respuesta, token);
    }

    /** Cierra la sesión de este navegador, si la hay, y caduca su cookie (FR-009). */
    @Transactional
    public void cerrar(HttpServletRequest peticion, HttpServletResponse respuesta) {
        cookie.leer(peticion).ifPresent(this::borrar);
        cookie.borrar(respuesta);
    }

    /**
     * El cliente de la cookie {@code SESION}, renovando su último uso. Si la sesión no existe, ha
     * caducado por inactividad o su cuenta ya no existe, la borra, caduca la cookie y la petición sigue
     * como la de un visitante.
     */
    @Transactional
    Optional<Cliente> dePeticion(HttpServletRequest peticion, HttpServletResponse respuesta) {
        Optional<String> token = cookie.leer(peticion);
        if (token.isEmpty()) {
            return Optional.empty();
        }
        String hash = CookieSesion.hash(token.get());
        Optional<Cliente> cliente = jdbc.query("""
                with vigente as (
                    update sesion set ultimo_uso = now()
                    where token_hash = ? and ultimo_uso >= now() - make_interval(secs => ?)
                    returning usuario_id)
                select u.id, u.nombre_usuario from vigente v join usuario u on u.id = v.usuario_id""",
                (rs, n) -> new Cliente(rs.getLong(1), rs.getString(2)), hash, (double) inactividad.toSeconds())
                .stream().findFirst();
        if (cliente.isEmpty()) {
            jdbc.update("delete from sesion where token_hash = ?", hash);
            cookie.borrar(respuesta);
        }
        return cliente;
    }

    private void borrar(String token) {
        jdbc.update("delete from sesion where token_hash = ?", CookieSesion.hash(token));
    }
}
