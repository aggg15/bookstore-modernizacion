package bookstore.catalogo.libros;

import bookstore.catalogo.api.LibroResumen;
import bookstore.catalogo.api.PaginaLibros;
import bookstore.catalogo.api.Referencia;
import bookstore.catalogo.precio.CalculadoraPrecios;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

/** Convierte libros en {@link LibroResumen}: autores por nombre y precio de venta calculado aquí (FR-005). */
@Component
public class ResumenLibros {

    /** Orden por punto de código, el mismo que {@code COLLATE "C"} en PostgreSQL y Derby en el legacy. */
    public static final Comparator<String> POR_PUNTO_DE_CODIGO =
            (a, b) -> Arrays.compare(a.codePoints().toArray(), b.codePoints().toArray());

    private static final String MONEDA = "EUR";

    private final CalculadoraPrecios calculadora;

    ResumenLibros(CalculadoraPrecios calculadora) {
        this.calculadora = calculadora;
    }

    public LibroResumen resumen(Libro libro) {
        List<Referencia> autores = libro.getAutores().stream()
                .sorted(Comparator.comparing(Autor::getNombre, POR_PUNTO_DE_CODIGO).thenComparing(Autor::getId))
                .map(a -> new Referencia(a.getId(), a.getNombre()))
                .toList();
        String precio = calculadora.precioVenta(libro.getPrecioLista(), libro.getDescuento()).toPlainString();
        return new LibroResumen(libro.getId(), libro.getTitulo(), autores, precio, MONEDA, libro.getMiniatura());
    }

    public List<LibroResumen> resumenes(List<Libro> libros) {
        return libros.stream().map(this::resumen).toList();
    }

    public PaginaLibros pagina(Page<Libro> pagina) {
        return new PaginaLibros(pagina.getNumber(), pagina.getSize(), pagina.getTotalElements(),
                pagina.getTotalPages(), resumenes(pagina.getContent()));
    }
}
