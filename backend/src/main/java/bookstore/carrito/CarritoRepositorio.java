package bookstore.carrito;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** Acceso a los carritos por su propietario: visitante o cuenta (research.md R3 y R4 de 003, R5 de 004). */
interface CarritoRepositorio extends Repository<Carrito, Long> {

    /** Crea el carrito si no existe; dos altas simultáneas acaban en el mismo (RULE-019). */
    default void crearSiNoExiste(Propietario propietario) {
        switch (propietario) {
            case Propietario.Visitante v -> crearDeVisitante(v.hash());
            case Propietario.Cuenta c -> crearDeCuenta(c.usuarioId());
        }
    }

    /** El carrito con su fila bloqueada hasta el final de la transacción (RULE-021). */
    default Optional<Carrito> bloquear(Propietario propietario) {
        return switch (propietario) {
            case Propietario.Visitante v -> bloquearDeVisitante(v.hash());
            case Propietario.Cuenta c -> bloquearDeCuenta(c.usuarioId());
        };
    }

    /** El carrito, sin bloquear, para leerlo. */
    default Optional<Carrito> buscar(Propietario propietario) {
        return switch (propietario) {
            case Propietario.Visitante v -> buscarDeVisitante(v.hash());
            case Propietario.Cuenta c -> buscarDeCuenta(c.usuarioId());
        };
    }

    /** Borra el carrito de visitante si no ha cambiado desde {@code limite}: se trata como inexistente (R2). */
    @Modifying
    @Query(value = "delete from carrito where propietario_hash = :hash and actualizado_en < :limite",
            nativeQuery = true)
    int borrarSiCaducado(@Param("hash") String hash, @Param("limite") Instant limite);

    /** Borra todos los carritos de visitante caducados; los de cuenta no caducan (FR-003). */
    @Modifying
    @Query(value = "delete from carrito where usuario_id is null and actualizado_en < :limite",
            nativeQuery = true)
    int borrarCaducados(@Param("limite") Instant limite);

    @Modifying
    @Query(value = """
            insert into carrito (propietario_hash) values (:hash)
            on conflict (propietario_hash) do nothing""", nativeQuery = true)
    void crearDeVisitante(@Param("hash") String hash);

    @Modifying
    @Query(value = """
            insert into carrito (usuario_id) values (:usuarioId)
            on conflict (usuario_id) do nothing""", nativeQuery = true)
    void crearDeCuenta(@Param("usuarioId") long usuarioId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Carrito c where c.propietarioHash = :hash")
    Optional<Carrito> bloquearDeVisitante(@Param("hash") String hash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Carrito c where c.usuarioId = :usuarioId")
    Optional<Carrito> bloquearDeCuenta(@Param("usuarioId") long usuarioId);

    @Query("select c from Carrito c where c.propietarioHash = :hash")
    Optional<Carrito> buscarDeVisitante(@Param("hash") String hash);

    @Query("select c from Carrito c where c.usuarioId = :usuarioId")
    Optional<Carrito> buscarDeCuenta(@Param("usuarioId") long usuarioId);
}
