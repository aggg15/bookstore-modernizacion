package bookstore.catalogo.libros;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Set;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Immutable;

/** Libro del catálogo, de solo lectura (RULE-017). Las columnas que solo usa 002 no se mapean aquí. */
@Entity
@Immutable
@Table(name = "libro")
public class Libro {

    @Id
    private Long id;

    @Column(nullable = false)
    private String isbn;

    @Column(nullable = false)
    private String titulo;

    @Column(name = "precio_lista", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioLista;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal descuento;

    private String miniatura;

    @Column(nullable = false)
    private boolean destacado;

    @Column(name = "categoria_id")
    private Long categoriaId;

    @ManyToMany
    @JoinTable(name = "libro_autor",
            joinColumns = @JoinColumn(name = "libro_id"),
            inverseJoinColumns = @JoinColumn(name = "autor_id"))
    @BatchSize(size = 20)
    private Set<Autor> autores;

    protected Libro() {}

    public Long getId() {
        return id;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitulo() {
        return titulo;
    }

    public BigDecimal getPrecioLista() {
        return precioLista;
    }

    public BigDecimal getDescuento() {
        return descuento;
    }

    public String getMiniatura() {
        return miniatura;
    }

    public boolean isDestacado() {
        return destacado;
    }

    public Long getCategoriaId() {
        return categoriaId;
    }

    public Set<Autor> getAutores() {
        return autores;
    }
}
