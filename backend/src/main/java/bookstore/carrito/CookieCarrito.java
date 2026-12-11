package bookstore.carrito;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * Cookie {@code CARRITO} que identifica al visitante dueño del carrito (research.md R3 de 003, FR-013).
 * El valor es un token aleatorio de 256 bits; la base de datos solo guarda su SHA-256. En 004 dura lo
 * mismo que el carrito de visitante (30 días, FR-001 a FR-003) y se reemite en cada cambio (research R1).
 */
@Component
class CookieCarrito {

    static final String NOMBRE = "CARRITO";
    private static final Pattern FORMATO = Pattern.compile("[A-Za-z0-9_-]{43}");
    private static final SecureRandom AZAR = new SecureRandom();

    private final boolean segura;
    private final Duration duracion;

    CookieCarrito(@Value("${bookstore.carrito.cookie-segura:false}") boolean segura,
            @Value("${bookstore.carrito.caducidad-visitante:P30D}") Duration duracion) {
        this.segura = segura;
        this.duracion = duracion;
    }

    /** El token de la petición, si viene y tiene el formato esperado; si no, se trata como ausente. */
    Optional<String> leer(HttpServletRequest peticion) {
        Cookie[] cookies = peticion.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        return Arrays.stream(cookies)
                .filter(c -> NOMBRE.equals(c.getName()))
                .map(Cookie::getValue)
                .filter(v -> v != null && FORMATO.matcher(v).matches())
                .findFirst();
    }

    /** Un token nuevo, que se envía al navegador con {@link #escribir}. */
    String nuevo() {
        byte[] bytes = new byte[32];
        AZAR.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Envía la cookie con la duración completa: cada cambio vuelve a contar los 30 días (FR-003). */
    void escribir(HttpServletResponse respuesta, String token) {
        enviar(respuesta, token, duracion);
    }

    /** Caduca la cookie: al iniciar sesión (el carrito pasa a la cuenta) y al cerrarla (research R6, R7). */
    void borrar(HttpServletResponse respuesta) {
        enviar(respuesta, "", Duration.ZERO);
    }

    private void enviar(HttpServletResponse respuesta, String valor, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(NOMBRE, valor)
                .httpOnly(true)
                .secure(segura)
                .sameSite("Lax")
                .path("/api")
                .maxAge(maxAge)
                .build();
        respuesta.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /** SHA-256 del token en hexadecimal: es lo único que se guarda (research.md R3). */
    static String hash(String token) {
        try {
            byte[] resumen = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(resumen);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
