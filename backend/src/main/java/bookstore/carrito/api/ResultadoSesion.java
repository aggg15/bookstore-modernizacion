package bookstore.carrito.api;

import java.util.List;

/**
 * Respuesta de «iniciar sesión» (004): el carrito de la cuenta ya combinado y los avisos de lo que no
 * ha cabido por los límites de 003 (FR-007).
 */
public record ResultadoSesion(String usuario, CarritoVista carrito, List<String> avisos) {}
