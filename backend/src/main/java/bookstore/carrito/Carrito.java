package bookstore.carrito;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.sql.Types;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Carrito de un propietario (RULE-019). Lo crea el repositorio con {@code on conflict do nothing}
 * (research.md R4), así que aquí no se construye: solo se lee y se modifica con la fila bloqueada.
 */
@Entity
@Table(name = "carrito")
class Carrito {

    @Id
    private Long id;

    @JdbcTypeCode(Types.CHAR)
    @Column(name = "propietario_hash", updatable = false, columnDefinition = "char(64)")
    private String propietarioHash;

    /** Cuenta dueña del carrito (004, research R5); nulo en los carritos de visitante. */
    @Column(name = "usuario_id", updatable = false)
    private Long usuarioId;

    /** Último cambio: cuenta los 30 días de caducidad del carrito de visitante (004, FR-003). */
    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    /** En orden de alta (FR-009, RULE-031). */
    @OneToMany(mappedBy = "carrito", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<LineaCarrito> lineas = new ArrayList<>();

    protected Carrito() {}

    Long getId() {
        return id;
    }

    List<LineaCarrito> getLineas() {
        return lineas;
    }

    Optional<LineaCarrito> lineaDelLibro(long libroId) {
        return lineas.stream().filter(l -> l.getLibroId() == libroId).findFirst();
    }

    Optional<LineaCarrito> linea(long lineaId) {
        return lineas.stream().filter(l -> l.getId() == lineaId).findFirst();
    }

    /** Anota un cambio (añadir, cantidad, quitar); solo verlo no cuenta (FR-003). */
    void tocar() {
        actualizadoEn = Instant.now();
    }

    void anadir(LineaCarrito linea) {
        lineas.add(linea);
    }

    void quitar(LineaCarrito linea) {
        lineas.remove(linea);
    }
}
