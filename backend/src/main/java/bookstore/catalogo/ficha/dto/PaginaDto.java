package bookstore.catalogo.ficha.dto;

import java.util.List;

/** Formato {@code Pagina} del contrato (página desde 0) con sus {@code elementos}. */
public record PaginaDto<T>(int pagina, int tamano, long totalElementos, int totalPaginas, List<T> elementos) {

    public static <T> PaginaDto<T> de(int pagina, int tamano, long total, List<T> elementos) {
        return new PaginaDto<>(pagina, tamano, total, (int) ((total + tamano - 1) / tamano), elementos);
    }
}
