package bookstore.catalogo.ficha;

import bookstore.catalogo.ficha.dto.ComentarioDto;
import bookstore.catalogo.ficha.dto.FichaLibroDto;
import bookstore.catalogo.ficha.dto.PaginaDto;
import bookstore.catalogo.ficha.dto.NuevaValoracion;
import bookstore.catalogo.ficha.dto.NuevoComentario;
import bookstore.catalogo.ficha.dto.ResenaDto;
import bookstore.catalogo.ficha.dto.ValoracionDto;
import bookstore.comun.errores.SesionNecesaria;
import bookstore.comun.identidad.Cliente;
import bookstore.comun.identidad.Sesiones;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API de la ficha de libro (002, contracts/ficha-libro.openapi.yaml). Las lecturas son públicas. No hay
 * ninguna operación de escritura sobre reseñas (RULE-018). Comentar y valorar (historia 3) exigen la
 * sesión de 004, comprobada aquí en cada petición (RULE-010, FR-016). El nombre de cada método es el
 * {@code operationId} del contrato.
 */
@RestController
@RequestMapping("/api/catalogo/libros/{libroId}")
class FichaLibroControlador {

    private final FichaLibroServicio ficha;
    private final Sesiones sesiones;

    FichaLibroControlador(FichaLibroServicio ficha, Sesiones sesiones) {
        this.ficha = ficha;
        this.sesiones = sesiones;
    }

    @PostMapping("/comentarios")
    ResponseEntity<ComentarioDto> crearComentario(
            @PathVariable @Min(value = 1, message = "Debe ser 1 o mayor.") long libroId,
            @Valid @RequestBody NuevoComentario nuevo) {
        ComentarioDto comentario = ficha.comentar(libroId, cliente().id(), nuevo.texto());
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).body(comentario);
    }

    @PutMapping("/valoracion")
    ResponseEntity<ValoracionDto> valorarLibro(
            @PathVariable @Min(value = 1, message = "Debe ser 1 o mayor.") long libroId,
            @Valid @RequestBody NuevaValoracion nueva) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(ficha.valorar(libroId, cliente().id(), nueva.valor()));
    }

    /** El cliente con sesión; sin ella, 401 (RULE-010). */
    private Cliente cliente() {
        return sesiones.actual().orElseThrow(SesionNecesaria::new);
    }

    @GetMapping
    FichaLibroDto obtenerFichaLibro(@PathVariable @Min(value = 1, message = "Debe ser 1 o mayor.") long libroId) {
        return ficha.obtenerFicha(libroId);
    }

    @GetMapping("/comentarios")
    PaginaDto<ComentarioDto> listarComentarios(
            @PathVariable @Min(value = 1, message = "Debe ser 1 o mayor.") long libroId,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Debe ser 0 o mayor.") int pagina,
            @RequestParam(defaultValue = "" + FichaLibroServicio.COMENTARIOS_POR_PAGINA)
                    @Min(value = 1, message = "Debe estar entre 1 y 50.")
                    @Max(value = 50, message = "Debe estar entre 1 y 50.") int tamano) {
        return ficha.comentarios(libroId, pagina, tamano);
    }

    @GetMapping("/resenas")
    PaginaDto<ResenaDto> listarResenas(
            @PathVariable @Min(value = 1, message = "Debe ser 1 o mayor.") long libroId,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Debe ser 0 o mayor.") int pagina,
            @RequestParam(defaultValue = "" + FichaLibroServicio.RESENAS_POR_PAGINA)
                    @Min(value = 1, message = "Debe estar entre 1 y 50.")
                    @Max(value = 50, message = "Debe estar entre 1 y 50.") int tamano) {
        return ficha.resenas(libroId, pagina, tamano);
    }
}
