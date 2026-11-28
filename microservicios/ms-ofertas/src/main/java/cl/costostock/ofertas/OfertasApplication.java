package cl.costostock.ofertas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Microservicio de ofertas: catálogo de productos excedentes que publican los proveedores. */
@SpringBootApplication
public class OfertasApplication {
    public static void main(String[] args) {
        SpringApplication.run(OfertasApplication.class, args);
    }
}
