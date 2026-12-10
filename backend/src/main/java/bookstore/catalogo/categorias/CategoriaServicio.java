package bookstore.catalogo.categorias;

import bookstore.catalogo.api.CategoriaRaiz;
import bookstore.catalogo.api.DetalleCategoria;
import bookstore.catalogo.api.PaginaLibros;
import bookstore.catalogo.api.Referencia;
import bookstore.catalogo.libros.LibroRepositorio;
import bookstore.catalogo.libros.ResumenLibros;
import bookstore.comun.errores.RecursoNoEncontrado;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Árbol de categorías, detalle y libros de una categoría (FR-001, FR-003, FR-004, FR-006). */
@Service
@Transactional(readOnly = true)
public class CategoriaServicio {

    /** 20 libros por página (RULE-030). */
    public static final int TAMANO = 20;

    private final CategoriaRepositorio categorias;
    private final LibroRepositorio libros;
    private final ResumenLibros resumen;

    CategoriaServicio(CategoriaRepositorio categorias, LibroRepositorio libros, ResumenLibros resumen) {
        this.categorias = categorias;
        this.libros = libros;
        this.resumen = resumen;
    }

    /** Raíces y subcategorías por nombre en cada nivel (RULE-031). */
    public List<CategoriaRaiz> arbol() {
        List<Categoria> todas = categorias.todasPorNombre();
        return todas.stream()
                .filter(Categoria::esRaiz)
                .map(raiz -> new CategoriaRaiz(raiz.getId(), raiz.getNombre(), hijas(todas, raiz.getId())))
                .toList();
    }

    public DetalleCategoria detalle(long id) {
        List<Categoria> todas = categorias.todasPorNombre();
        Categoria categoria = buscar(todas, id);
        Referencia padre = categoria.esRaiz() ? null : referencia(buscar(todas, categoria.getPadreId()));
        List<Referencia> relacionadas = categorias.relacionadas(id).stream().map(CategoriaServicio::referencia).toList();
        return new DetalleCategoria(categoria.getId(), categoria.getNombre(), padre, hijas(todas, id), relacionadas);
    }

    /** Los libros de la categoría y, si es raíz, los de sus subcategorías (RULE-007), por título. */
    public PaginaLibros libros(long id, int pagina) {
        buscar(categorias.todasPorNombre(), id);
        return resumen.pagina(libros.deCategoria(id, PageRequest.of(pagina, TAMANO)));
    }

    private static List<Referencia> hijas(List<Categoria> todas, long padreId) {
        return todas.stream()
                .filter(c -> Long.valueOf(padreId).equals(c.getPadreId()))
                .map(CategoriaServicio::referencia)
                .toList();
    }

    private static Categoria buscar(List<Categoria> todas, long id) {
        return todas.stream()
                .filter(c -> c.getId() == id)
                .findFirst()
                .orElseThrow(() -> new RecursoNoEncontrado("Categoría no encontrada", "No existe la categoría " + id + "."));
    }

    private static Referencia referencia(Categoria c) {
        return new Referencia(c.getId(), c.getNombre());
    }
}
