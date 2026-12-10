package bookstore.carrito;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** Acceso a los carritos por el hash de su propietario (research.md R3 y R4). */
interface CarritoRepositorio extends Repository<Carrito, Long> {

    /** Crea el carrito si no existe; dos altas simultáneas acaban en el mismo (RULE-019). */
    @Modifying
    @Query(value = """
            insert into carrito (propietario_hash) values (:hash)
            on conflict (propietario_hash) do nothing""", nativeQuery = true)
    void crearSiNoExiste(@Param("hash") String hash);

    /** El carrito con su fila bloqueada hasta el final de la transacción (RULE-021). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Carrito c where c.propietarioHash = :hash")
    Optional<Carrito> bloquear(@Param("hash") String hash);

    /** El carrito, sin bloquear, para leerlo. */
    @Query("select c from Carrito c where c.propietarioHash = :hash")
    Optional<Carrito> buscarPorHash(@Param("hash") String hash);
}
