package bookstore.catalogo.libros;

import bookstore.catalogo.api.LibroResumen;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LibroServicio {

    private final LibroRepositorio libros;
    private final ResumenLibros resumen;

    LibroServicio(LibroRepositorio libros, ResumenLibros resumen) {
        this.libros = libros;
        this.resumen = resumen;
    }

    /** Destacados por título, sin paginar; lista vacía si no hay (FR-002, RULE-028). */
    public List<LibroResumen> destacados() {
        return resumen.resumenes(libros.destacados());
    }
}
