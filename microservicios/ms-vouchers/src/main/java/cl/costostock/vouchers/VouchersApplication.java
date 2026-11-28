package cl.costostock.vouchers;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Microservicio de vouchers: registra las compras y su comprobante de retiro. */
@SpringBootApplication
public class VouchersApplication {
    public static void main(String[] args) {
        SpringApplication.run(VouchersApplication.class, args);
    }
}
