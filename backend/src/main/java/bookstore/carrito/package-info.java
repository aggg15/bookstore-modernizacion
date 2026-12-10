/**
 * Módulo Carrito (003): el carrito del visitante, con sus líneas, cantidades e importes calculados en
 * el servidor (constitución IV). Del catálogo solo usa su API publicada ({@code catalogo :: api},
 * research.md R2); la persistencia duradera, el usuario y la combinación llegan con 004.
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "Carrito",
        allowedDependencies = {"catalogo :: api", "comun"})
package bookstore.carrito;
