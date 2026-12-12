package bookstore.comun.identidad;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crea o actualiza al arrancar las cuentas de prueba (D17, research R4). La contraseña viene de
 * {@code CUENTAS_PRUEBA_CONTRASENA} y solo se guarda su resumen bcrypt; si está vacía, no se crea
 * ninguna cuenta. Las cuentas del legacy no se migran (D15).
 */
@Component
class CuentasPrueba implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(CuentasPrueba.class);

    private final Usuarios usuarios;
    private final PasswordEncoder codificador;
    private final List<String> nombres;
    private final String contrasena;

    CuentasPrueba(Usuarios usuarios, PasswordEncoder codificador,
            @Value("${bookstore.cuentas-prueba.nombres:}") List<String> nombres,
            @Value("${bookstore.cuentas-prueba.contrasena:}") String contrasena) {
        this.usuarios = usuarios;
        this.codificador = codificador;
        this.nombres = nombres.stream().map(String::strip).filter(n -> !n.isEmpty()).toList();
        this.contrasena = contrasena;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (contrasena == null || contrasena.isBlank()) {
            LOG.info("Sin CUENTAS_PRUEBA_CONTRASENA: no se crean cuentas de prueba.");
            return;
        }
        for (String nombre : nombres) {
            usuarios.resumen(nombre).ifPresentOrElse(
                    resumen -> {
                        if (!codificador.matches(contrasena, resumen)) {
                            usuarios.cambiarResumen(nombre, codificador.encode(contrasena));
                        }
                    },
                    () -> usuarios.crear(nombre, codificador.encode(contrasena)));
        }
        LOG.info("Cuentas de prueba disponibles: {}", nombres.size());
    }
}
