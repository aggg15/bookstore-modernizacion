package bookstore.catalogo.api;

import java.math.BigDecimal;

/**
 * Lo que el carrito (003) necesita de un libro al añadirlo: título, miniatura y precio de venta del
 * momento, ya redondeado a dos decimales (RULE-001, D06). El carrito lo copia en la línea (RULE-020).
 */
public record LibroParaCarrito(long id, String titulo, String miniatura, BigDecimal precioVenta) {}
