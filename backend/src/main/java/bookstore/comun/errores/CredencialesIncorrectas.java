package bookstore.comun.errores;

/**
 * Inicio de sesión rechazado (004, FR-005, FR-011): 401 con el mismo mensaje si el usuario no existe, la
 * contraseña es incorrecta o la cuenta está bloqueada.
 */
public class CredencialesIncorrectas extends RuntimeException {

    public CredencialesIncorrectas() {
        super("Revisa el usuario y la contraseña e inténtalo de nuevo.");
    }
}
