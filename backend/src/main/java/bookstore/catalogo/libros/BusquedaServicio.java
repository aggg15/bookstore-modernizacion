package bookstore.catalogo.libros;

import bookstore.catalogo.api.PaginaLibros;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Búsqueda pública (FR-007 a FR-011, RULE-027, research.md R4). */
@Service
@Transactional(readOnly = true)
public class BusquedaServicio {

    /** 10 resultados por página (RULE-030). */
    public static final int TAMANO = 10;

    private final LibroRepositorio libros;
    private final ResumenLibros resumen;

    BusquedaServicio(LibroRepositorio libros, ResumenLibros resumen) {
        this.libros = libros;
        this.resumen = resumen;
    }

    /** {@code texto} ya recortado; vacío devuelve todo el catálogo. */
    public PaginaLibros buscar(String texto, int pagina) {
        return resumen.pagina(libros.buscar("%" + escapar(texto) + "%", PageRequest.of(pagina, TAMANO)));
    }

    /** {@code \}, {@code %} y {@code _} se buscan tal cual (FR-009). */
    static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
