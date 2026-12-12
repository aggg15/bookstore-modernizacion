package bookstore.carrito.api;

/** Quién tiene la sesión en este navegador; {@code usuario} es nulo si es un visitante (004). */
public record EstadoSesion(String usuario) {}
