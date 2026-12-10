package bookstore.catalogo.api;

import java.util.Optional;

/** Consultas que el catálogo publica para otros módulos (research.md R2 de 003). Solo lectura. */
public interface CatalogoConsultas {

    /** El libro con su precio de venta actual, o vacío si no existe. */
    Optional<LibroParaCarrito> libroParaCarrito(long id);
}
