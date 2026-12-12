package bookstore.comun.identidad;

/**
 * El cliente con sesión iniciada (004, research R3): es el principal del contexto de seguridad. Solo
 * hay cuentas de cliente, sin roles (FR-005, D15).
 */
public record Cliente(long id, String nombreUsuario) {}
