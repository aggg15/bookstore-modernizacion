package bookstore.comun.identidad;

import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Comprueba usuario y contraseña (004, FR-005, FR-011, research R4). No distingue usuario inexistente,
 * contraseña incorrecta ni cuenta bloqueada: en los tres casos devuelve vacío, y siempre calcula un
 * bcrypt, para que tampoco el tiempo de respuesta lo revele.
 */
@Service
public class Autenticacion {

    static final int FALLOS_MAXIMOS = 5;
    static final int MINUTOS_BLOQUEO = 15;

    private final Usuarios usuarios;
    private final PasswordEncoder codificador;
    private final String resumenFicticio;

    Autenticacion(Usuarios usuarios, PasswordEncoder codificador) {
        this.usuarios = usuarios;
        this.codificador = codificador;
        this.resumenFicticio = codificador.encode(UUID.randomUUID().toString());
    }

    /** El cliente si las credenciales son correctas y la cuenta no está bloqueada. */
    @Transactional
    public Optional<Cliente> autenticar(String nombreUsuario, String contrasena) {
        Optional<Usuarios.Credencial> credencial = usuarios.bloquear(nombreUsuario);
        if (credencial.isEmpty()) {
            codificador.matches(contrasena, resumenFicticio);
            return Optional.empty();
        }
        Usuarios.Credencial c = credencial.get();
        boolean correcta = codificador.matches(contrasena, c.contrasenaHash());
        if (usuarios.bloqueada(c.id())) {
            return Optional.empty();
        }
        if (!correcta) {
            usuarios.fallo(c.id(), FALLOS_MAXIMOS, MINUTOS_BLOQUEO);
            return Optional.empty();
        }
        usuarios.acierto(c.id());
        return Optional.of(new Cliente(c.id(), c.nombreUsuario()));
    }
}
