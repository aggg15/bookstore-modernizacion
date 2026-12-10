package bookstore.comun.errores;

/** El recurso pedido no existe: se responde 404 con {@code title} = {@code titulo} (D08). */
public class RecursoNoEncontrado extends RuntimeException {

    private final String titulo;

    public RecursoNoEncontrado(String titulo, String detalle) {
        super(detalle);
        this.titulo = titulo;
    }

    public String titulo() {
        return titulo;
    }
}
