package bookstore.carrito;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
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
 * Cookie de sesión {@code CARRITO} que identifica al propietario del carrito (research.md R3, FR-013).
 * El valor es un token aleatorio de 256 bits; la base de datos solo guarda su SHA-256. Sin
 * {@code Max-Age}: el navegador la borra al cerrarse. 004 la hará duradera.
 */
@Component
class CookieCarrito {

    static final String NOMBRE = "CARRITO";
    private static final Pattern FORMATO = Pattern.compile("[A-Za-z0-9_-]{43}");
    private static final SecureRandom AZAR = new SecureRandom();

    private final boolean segura;

    CookieCarrito(@Value("${bookstore.carrito.cookie-segura:false}") boolean segura) {
        this.segura = segura;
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

    void escribir(HttpServletResponse respuesta, String token) {
        ResponseCookie cookie = ResponseCookie.from(NOMBRE, token)
                .httpOnly(true)
                .secure(segura)
                .sameSite("Lax")
                .path("/api")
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
