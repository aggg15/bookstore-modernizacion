package bookstore.comun.seguridad;

import bookstore.comun.identidad.FiltroSesion;
import bookstore.comun.identidad.Sesiones;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;

/**
 * Denegación por defecto (constitución V, research.md R7). Están abiertas las lecturas del catálogo
 * (001, RULE-017), las operaciones del carrito (003) y la sesión del cliente (004); todo lo demás se
 * rechaza. La sesión la pone {@link FiltroSesion} a partir de la cookie {@code SESION} (D16).
 * CSRF con la cookie {@code XSRF-TOKEN} y la cabecera {@code X-XSRF-TOKEN} (D08), que usa el frontend.
 */
@Configuration(proxyBeanMethods = false)
public class ConfiguracionSeguridad {

    private static final String DENEGADO = """
            {"type":"about:blank","title":"Acceso denegado","status":403,\
            "detail":"No tienes permiso para esta operación."}""";

    @Bean
    SecurityFilterChain cadenaSeguridad(HttpSecurity http, Sesiones sesiones) throws Exception {
        return http
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.GET, "/api/catalogo/**").permitAll()
                        // Carrito sin cuenta (RULE-010, research.md R7 de 003): solo sus 6 operaciones.
                        .requestMatchers(HttpMethod.GET, "/api/carrito").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/carrito/lineas",
                                "/api/carrito/lineas/{lineaId}/incremento",
                                "/api/carrito/lineas/{lineaId}/decremento").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/api/carrito/lineas/{lineaId}/cantidad").permitAll()
                        .requestMatchers(HttpMethod.DELETE, "/api/carrito/lineas/{lineaId}").permitAll()
                        // Comentar y valorar (002, historia 3): abiertas aquí, y el controlador exige la
                        // sesión de 004 en cada petición (RULE-010) y responde 401 sin ella.
                        .requestMatchers(HttpMethod.POST, "/api/catalogo/libros/{libroId}/comentarios").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/api/catalogo/libros/{libroId}/valoracion").permitAll()
                        // Sesión del cliente (004, contracts/sesion.openapi.yaml).
                        .requestMatchers(HttpMethod.GET, "/api/sesion").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/sesion").permitAll()
                        .requestMatchers(HttpMethod.DELETE, "/api/sesion").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/v3/api-docs/**",
                                "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .anyRequest().denyAll())
                .csrf(c -> c.spa())
                .addFilterBefore(new FiltroSesion(sesiones), AnonymousAuthenticationFilter.class)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // El contexto de la sesión de 004 vive solo en la petición (FiltroSesion). Sin esto, la
                // gestión de sesiones lo tomaría por un inicio de sesión nuevo en cada petición y rotaría
                // el token CSRF cada vez (FR-012).
                .securityContext(c -> c.securityContextRepository(new RequestAttributeSecurityContextRepository()))
                .formLogin(f -> f.disable())
                .httpBasic(b -> b.disable())
                .logout(l -> l.disable())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> denegar(res))
                        .accessDeniedHandler((req, res, ex) -> denegar(res)))
                .build();
    }

    private static void denegar(jakarta.servlet.http.HttpServletResponse res) throws java.io.IOException {
        res.setStatus(HttpStatus.FORBIDDEN.value());
        res.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write(DENEGADO);
    }
}
