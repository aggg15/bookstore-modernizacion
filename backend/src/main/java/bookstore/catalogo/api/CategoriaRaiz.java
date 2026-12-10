package bookstore.catalogo.api;

import java.util.List;

/** Una raíz del árbol con sus subcategorías, por nombre (FR-001). */
public record CategoriaRaiz(long id, String nombre, List<Referencia> subcategorias) {}
