package bookstore.catalogo.api;

import java.util.List;

/** Formato {@code Pagina} del contrato (pagina desde 0) con sus {@code elementos}. */
public record PaginaLibros(int pagina, int tamano, long totalElementos, int totalPaginas, List<LibroResumen> elementos) {}
