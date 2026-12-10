package bookstore.catalogo;

import static org.assertj.core.api.Assertions.assertThat;

import bookstore.catalogo.api.CatalogoConsultas;
import bookstore.catalogo.api.LibroParaCarrito;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** La consulta que el catálogo publica para el carrito (003, research.md R2). */
class ConsultasCatalogoIT extends ApiCatalogoIT {

    @Autowired CatalogoConsultas consultas;

    @Test
    @DisplayName("RULE-001 el catálogo da al carrito el precio de venta redondeado")
    void libroParaCarrito() {
        LibroParaCarrito libro1 = consultas.libroParaCarrito(1).orElseThrow();
        assertThat(libro1.id()).isEqualTo(1);
        assertThat(libro1.titulo()).startsWith("Materials, Structures, and Standards");
        assertThat(libro1.miniatura()).isEqualTo("/imagenes/libros/1-mini.jpg");
        assertThat(libro1.precioVenta()).isEqualTo("26.67");

        assertThat(consultas.libroParaCarrito(2).orElseThrow().precioVenta()).isEqualTo("63.08");
        assertThat(consultas.libroParaCarrito(11).orElseThrow().precioVenta()).isEqualTo("55.15");
        assertThat(consultas.libroParaCarrito(999)).isEmpty();
    }
}
