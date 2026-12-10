/**
 * Módulo Carrito (003): el carrito del visitante, con sus líneas, cantidades e importes calculados en
 * el servidor (constitución IV). Del catálogo solo usa su API publicada ({@code catalogo :: api} y la escala de {@code catalogo :: precio},
 * research.md R2); la persistencia duradera, el usuario y la combinación llegan con 004.
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "Carrito",
        allowedDependencies = {"catalogo :: api", "catalogo :: precio", "comun"})
package bookstore.carrito;
