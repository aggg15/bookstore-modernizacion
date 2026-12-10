package bookstore.carrito.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo de «iniciar sesión» (004, contracts/sesion.openapi.yaml). */
public record Credenciales(
        @NotBlank(message = "Escribe tu usuario.") @Size(max = 50, message = "Escribe tu usuario.") String usuario,
        @NotBlank(message = "Escribe tu contraseña.") @Size(max = 100, message = "Escribe tu contraseña.")
                String contrasena) {}
