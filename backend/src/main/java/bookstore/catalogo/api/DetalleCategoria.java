package bookstore.catalogo.api;

import java.util.List;

/** Una categoría con su padre ({@code null} si es raíz), subcategorías y relacionadas (FR-004, FR-006). */
public record DetalleCategoria(
        long id, String nombre, Referencia padre, List<Referencia> subcategorias, List<Referencia> relacionadas) {}
