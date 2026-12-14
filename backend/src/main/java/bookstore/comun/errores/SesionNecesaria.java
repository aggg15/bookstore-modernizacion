package bookstore.comun.errores;

/**
 * La operación exige haber iniciado sesión (002 FR-016, RULE-010): 401. Se comprueba en el servidor en
 * cada petición, no solo ocultando los botones.
 */
public class SesionNecesaria extends RuntimeException {

    public SesionNecesaria() {
        super("Para comentar o valorar hay que iniciar sesión.");
    }
}
