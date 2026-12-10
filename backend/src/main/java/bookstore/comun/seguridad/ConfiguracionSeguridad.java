package bookstore.comun.seguridad;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Denegación por defecto (constitución V, research.md R7). En 001 solo hay lecturas públicas del
 * catálogo (RULE-017): todo lo demás se rechaza. La identidad (inicio de sesión) llega con 004.
 * CSRF con la cookie {@code XSRF-TOKEN} y la cabecera {@code X-XSRF-TOKEN} (D08), que usa el frontend.
 */
@Configuration(proxyBeanMethods = false)
public class ConfiguracionSeguridad {

    private static final String DENEGADO = """
            {"type":"about:blank","title":"Acceso denegado","status":403,\
            "detail":"No tienes permiso para esta operación."}""";

    @Bean
    SecurityFilterChain cadenaSeguridad(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.GET, "/api/catalogo/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/v3/api-docs/**",
                                "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .anyRequest().denyAll())
                .csrf(c -> c.spa())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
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
