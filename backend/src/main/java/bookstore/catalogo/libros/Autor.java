package bookstore.catalogo.libros;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "autor")
public class Autor {

    @Id
    private Long id;

    @Column(nullable = false)
    private String nombre;

    protected Autor() {}

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }
}
