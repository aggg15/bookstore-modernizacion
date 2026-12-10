package bookstore;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/** Principio II: los módulos solo se usan a través de su API publicada (R2). */
class ModulosTest {

    @Test
    @DisplayName("Principio II los módulos respetan sus límites")
    void modulosRespetanSusLimites() {
        ApplicationModules.of(BookstoreApplication.class).verify();
    }
}
