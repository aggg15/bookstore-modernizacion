package bookstore.catalogo.ficha;

import bookstore.catalogo.ficha.dto.ComentarioDto;
import bookstore.catalogo.ficha.dto.FichaLibroDto;
import bookstore.catalogo.ficha.dto.PaginaDto;
import bookstore.catalogo.ficha.dto.ResenaDto;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API de la ficha de libro (002, contracts/ficha-libro.openapi.yaml). Las lecturas son públicas. No hay
 * ninguna operación de escritura sobre reseñas (RULE-018); comentar y valorar llegan con la identidad
 * de 004 (historia 3). El nombre de cada método es el {@code operationId} del contrato.
 */
@RestController
@RequestMapping("/api/catalogo/libros/{libroId}")
class FichaLibroControlador {

    private final FichaLibroServicio ficha;

    FichaLibroControlador(FichaLibroServicio ficha) {
        this.ficha = ficha;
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
