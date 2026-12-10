package bookstore.catalogo.libros;

import bookstore.catalogo.api.CatalogoConsultas;
import bookstore.catalogo.api.LibroParaCarrito;
import bookstore.catalogo.precio.CalculadoraPrecios;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implementación de {@link CatalogoConsultas}: el precio sale de {@link CalculadoraPrecios} (D06). */
@Service
@Transactional(readOnly = true)
class ConsultasCatalogo implements CatalogoConsultas {

    private final LibroRepositorio libros;
    private final CalculadoraPrecios precios;

    ConsultasCatalogo(LibroRepositorio libros, CalculadoraPrecios precios) {
        this.libros = libros;
        this.precios = precios;
    }

    @Override
    public Optional<LibroParaCarrito> libroParaCarrito(long id) {
        return libros.findById(id).map(l -> new LibroParaCarrito(
                l.getId(), l.getTitulo(), l.getMiniatura(),
                precios.precioVenta(l.getPrecioLista(), l.getDescuento())));
    }
}
