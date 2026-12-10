package bookstore.comun.errores;

/** Un parámetro de la petición no es válido: 400 con {@code errores[{campo, mensaje}]} (D08). */
public class ParametroNoValido extends RuntimeException {

    private final String campo;

    public ParametroNoValido(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String campo() {
        return campo;
    }
}
