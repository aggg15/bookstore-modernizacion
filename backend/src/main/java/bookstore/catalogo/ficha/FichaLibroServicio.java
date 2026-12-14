package bookstore.catalogo.ficha;

import bookstore.catalogo.ficha.dto.ComentarioDto;
import bookstore.catalogo.ficha.dto.FichaLibroDto;
import bookstore.catalogo.ficha.dto.ImportesDto;
import bookstore.catalogo.ficha.dto.PaginaDto;
import bookstore.catalogo.ficha.dto.ResenaDto;
import bookstore.catalogo.ficha.dto.ValoracionDto;
import bookstore.catalogo.ficha.persistencia.FichaConsultas;
import bookstore.catalogo.ficha.persistencia.FichaEscrituras;
import bookstore.catalogo.ficha.persistencia.FichaConsultas.LibroFila;
import bookstore.catalogo.ficha.persistencia.FichaConsultas.Votos;
import bookstore.catalogo.precio.CalculadoraPrecios;
import bookstore.comun.errores.RecursoNoEncontrado;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ficha de libro, comentarios y reseñas (002, historias 1 y 2), y comentar y valorar (historia 3). Las
 * dos escrituras exigen un cliente con sesión, que comprueba el controlador (RULE-010).
 */
@Service
@Transactional(readOnly = true)
public class FichaLibroServicio {

    /** 10 comentarios y 5 reseñas por página (RULE-030). */
    public static final int COMENTARIOS_POR_PAGINA = 10;
    public static final int RESENAS_POR_PAGINA = 5;

    private static final String MONEDA = "EUR";

    private final FichaConsultas consultas;
    private final FichaEscrituras escrituras;
    private final CalculadoraPrecios calculadora;

    FichaLibroServicio(FichaConsultas consultas, FichaEscrituras escrituras, CalculadoraPrecios calculadora) {
        this.consultas = consultas;
        this.escrituras = escrituras;
        this.calculadora = calculadora;
    }

    /** Publica el comentario con la fecha del servidor y su autor (RULE-012, FR-017, FR-018). */
    @Transactional
    public ComentarioDto comentar(long libroId, long autorId, String texto) {
        comprobarQueExiste(libroId);
        return escrituras.comentar(libroId, autorId, texto);
    }

    /** Da o cambia el voto del usuario y devuelve la valoración media del libro (RULE-006, RULE-011). */
    @Transactional
    public ValoracionDto valorar(long libroId, long usuarioId, int valor) {
        comprobarQueExiste(libroId);
        escrituras.votar(libroId, usuarioId, valor);
        return valoracion(consultas.votos(libroId));
    }

    public FichaLibroDto obtenerFicha(long libroId) {
        LibroFila libro = consultas.libro(libroId).orElseThrow(() -> noEncontrado(libroId));
        return new FichaLibroDto(libro.id(), libro.titulo(), libro.isbn(), libro.descripcion(), libro.categoria(),
                consultas.autores(libroId), libro.idioma(), libro.paginas(), libro.publicado(), libro.portada(),
                importes(libro), valoracion(consultas.votos(libroId)),
                consultas.numComentarios(libroId), consultas.numResenas(libroId));
    }

    public PaginaDto<ComentarioDto> comentarios(long libroId, int pagina, int tamano) {
        comprobarQueExiste(libroId);
        return PaginaDto.de(pagina, tamano, consultas.numComentarios(libroId), consultas.comentarios(libroId, pagina, tamano));
    }

    public PaginaDto<ResenaDto> resenas(long libroId, int pagina, int tamano) {
        comprobarQueExiste(libroId);
        return PaginaDto.de(pagina, tamano, consultas.numResenas(libroId), consultas.resenas(libroId, pagina, tamano));
    }

    /** RULE-001 y RULE-002 con la calculadora de 001; descuento como porcentaje con dos decimales (RULE-026). */
    private ImportesDto importes(LibroFila libro) {
        BigDecimal descuento = libro.descuento() == null ? BigDecimal.ZERO : libro.descuento();
        return new ImportesDto(
                dosDecimales(libro.precioLista()),
                dosDecimales(descuento),
                calculadora.precioVenta(libro.precioLista(), descuento).toPlainString(),
                calculadora.ahorro(libro.precioLista(), descuento).toPlainString(),
                MONEDA);
    }

    private static ValoracionDto valoracion(Votos votos) {
        String media = votos.media() == null ? null : votos.media().setScale(1, RoundingMode.HALF_UP).toPlainString();
        return new ValoracionDto(media, votos.votos());
    }

    private static String dosDecimales(BigDecimal valor) {
        return valor.setScale(CalculadoraPrecios.ESCALA, CalculadoraPrecios.REDONDEO).toPlainString();
    }

    private void comprobarQueExiste(long libroId) {
        if (!consultas.existe(libroId)) {
            throw noEncontrado(libroId);
        }
    }

    private static RecursoNoEncontrado noEncontrado(long libroId) {
        return new RecursoNoEncontrado("Libro no encontrado", "No existe el libro " + libroId + ".");
    }
}
