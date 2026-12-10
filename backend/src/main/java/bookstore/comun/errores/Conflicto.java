package bookstore.comun.errores;

/**
 * La operación es válida pero el estado actual no la permite (por ejemplo, un límite del carrito):
 * se responde 409 con {@code title} = {@code titulo} y nada cambia (D08).
 */
public class Conflicto extends RuntimeException {

    private final String titulo;

    public Conflicto(String titulo, String detalle) {
        super(detalle);
        this.titulo = titulo;
    }

    public String titulo() {
        return titulo;
    }
}
