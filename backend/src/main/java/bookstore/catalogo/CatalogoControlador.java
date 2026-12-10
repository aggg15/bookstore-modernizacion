package bookstore.catalogo;

import bookstore.catalogo.api.CategoriaRaiz;
import bookstore.catalogo.api.DetalleCategoria;
import bookstore.catalogo.api.LibroResumen;
import bookstore.catalogo.api.PaginaLibros;
import bookstore.catalogo.categorias.CategoriaServicio;
import bookstore.catalogo.libros.BusquedaServicio;
import bookstore.catalogo.libros.LibroServicio;
import bookstore.comun.errores.ParametroNoValido;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API pública del catálogo (contracts/catalogo.openapi.yaml). Solo lecturas: no hay ningún método de
 * escritura (RULE-017, FR-015). El nombre de cada método es el {@code operationId} del contrato.
 */
@RestController
@RequestMapping("/api/catalogo")
class CatalogoControlador {

    private static final int MAXIMO_BUSQUEDA = 100;

    private final CategoriaServicio categorias;
    private final LibroServicio libros;
    private final BusquedaServicio busqueda;

    CatalogoControlador(CategoriaServicio categorias, LibroServicio libros, BusquedaServicio busqueda) {
        this.categorias = categorias;
        this.libros = libros;
        this.busqueda = busqueda;
    }

    @GetMapping("/categorias")
    List<CategoriaRaiz> listarCategorias() {
        return categorias.arbol();
    }

    @GetMapping("/categorias/{categoriaId}")
    DetalleCategoria obtenerCategoria(
            @PathVariable @Min(value = 1, message = "Debe ser 1 o mayor.") long categoriaId) {
        return categorias.detalle(categoriaId);
    }

    @GetMapping("/categorias/{categoriaId}/libros")
    PaginaLibros listarLibrosDeCategoria(
            @PathVariable @Min(value = 1, message = "Debe ser 1 o mayor.") long categoriaId,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Debe ser 0 o mayor.") int pagina) {
        return categorias.libros(categoriaId, pagina);
    }

    @GetMapping("/destacados")
    List<LibroResumen> listarDestacados() {
        return libros.destacados();
    }

    @GetMapping("/libros")
    PaginaLibros buscarLibros(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Debe ser 0 o mayor.") int pagina) {
        String texto = q.strip();
        if (texto.length() > MAXIMO_BUSQUEDA) {
            throw new ParametroNoValido("q", "Como máximo " + MAXIMO_BUSQUEDA + " caracteres.");
        }
        return busqueda.buscar(texto, pagina);
    }
}
