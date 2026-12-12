package bookstore.comun.identidad;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Resumen adaptativo de las contraseñas (SC-007, research R4): bcrypt con el prefijo {@code {bcrypt}}. */
@Configuration(proxyBeanMethods = false)
class ConfiguracionIdentidad {

    @Bean
    PasswordEncoder codificadorContrasenas() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
