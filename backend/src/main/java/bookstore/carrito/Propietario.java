package bookstore.carrito;

/**
 * Dueño de un carrito (004, research R5): un visitante, por el SHA-256 de su cookie {@code CARRITO}, o
 * una cuenta. Nunca los dos (restricción {@code carrito_un_dueno} de V30, RULE-019).
 */
sealed interface Propietario {

    record Visitante(String hash) implements Propietario {}

    record Cuenta(long usuarioId) implements Propietario {}
}
