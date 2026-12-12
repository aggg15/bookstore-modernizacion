package bookstore.carrito;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activa las tareas programadas del carrito: la limpieza de carritos caducados (004, research R2). */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
class ProgramacionCarrito {}
