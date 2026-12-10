package bookstore.catalogo.categorias;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/** Categoría de dos niveles: {@code padreId} es {@code null} en las raíces (RULE-016). Solo lectura (RULE-017). */
@Entity
@Immutable
@Table(name = "categoria")
public class Categoria {

    @Id
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(name = "padre_id")
    private Long padreId;

    protected Categoria() {}

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public Long getPadreId() {
        return padreId;
    }

    public boolean esRaiz() {
        return padreId == null;
    }
}
