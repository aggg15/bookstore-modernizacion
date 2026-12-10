package bookstore.carrito;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/**
 * Una línea por libro (FR-005). Título, miniatura e importe unitario son copias del momento del alta y
 * no cambian (RULE-020). La cantidad va de 1 a 99 (FR-003); el esquema también lo exige.
 */
@Entity
@Table(name = "linea_carrito")
class LineaCarrito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "carrito_id", nullable = false, updatable = false)
    private Carrito carrito;

    @Column(name = "libro_id", nullable = false, updatable = false)
    private long libroId;

    @Column(nullable = false, updatable = false)
    private String titulo;

    @Column(updatable = false)
    private String miniatura;

    @Column(name = "importe_unitario", nullable = false, updatable = false, precision = 10, scale = 2)
    private BigDecimal importeUnitario;

    @Column(nullable = false)
    private int cantidad;

    protected LineaCarrito() {}

    LineaCarrito(Carrito carrito, long libroId, String titulo, String miniatura, BigDecimal importeUnitario,
            int cantidad) {
        this.carrito = carrito;
        this.libroId = libroId;
        this.titulo = titulo;
        this.miniatura = miniatura;
        this.importeUnitario = importeUnitario;
        this.cantidad = cantidad;
    }

    Long getId() {
        return id;
    }

    long getLibroId() {
        return libroId;
    }

    String getTitulo() {
        return titulo;
    }

    String getMiniatura() {
        return miniatura;
    }

    BigDecimal getImporteUnitario() {
        return importeUnitario;
    }

    int getCantidad() {
        return cantidad;
    }

    void setCantidad(int cantidad) {
        this.cantidad = cantidad;
    }

    CalculadoraImportesCarrito.Linea importes() {
        return new CalculadoraImportesCarrito.Linea(importeUnitario, cantidad);
    }
}
