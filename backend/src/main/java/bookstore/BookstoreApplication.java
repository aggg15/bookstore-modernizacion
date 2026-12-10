package bookstore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Backend de BookStore: monolito modular (constitución II). Cada paquete de primer nivel es un módulo:
 * {@code catalogo} (001 y 002), {@code comun} (piezas transversales) y, más adelante, {@code carrito} e
 * {@code identidad}.
 */
@SpringBootApplication
public class BookstoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookstoreApplication.class, args);
    }
}
