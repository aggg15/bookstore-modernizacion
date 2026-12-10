package bookstore.comun.identidad;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Pone en el contexto de seguridad al {@link Cliente} de la cookie {@code SESION} (004, research R3).
 * Lo añade {@code ConfiguracionSeguridad} a la cadena de Spring Security; no es un bean, para que no se
 * registre también como filtro del servidor.
 *
 * <p>El contexto también se guarda en el repositorio de la petición: si no, Spring Security tomaría la
 * sesión por un inicio de sesión nuevo en cada petición y rotaría el token CSRF cada vez (FR-012).
 */
public class FiltroSesion extends OncePerRequestFilter {

    private final Sesiones sesiones;
    private final SecurityContextRepository repositorio = new RequestAttributeSecurityContextRepository();

    public FiltroSesion(Sesiones sesiones) {
        this.sesiones = sesiones;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        sesiones.dePeticion(peticion, respuesta).ifPresent(cliente -> {
            SecurityContext contexto = SecurityContextHolder.createEmptyContext();
            contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(cliente, null, List.of()));
            SecurityContextHolder.setContext(contexto);
            repositorio.saveContext(contexto, peticion, respuesta);
        });
        cadena.doFilter(peticion, respuesta);
    }
}
