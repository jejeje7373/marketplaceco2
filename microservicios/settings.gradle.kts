// Proyecto con los microservicios propios de CostoStock (Spring Boot).
// Cada carpeta es un microservicio independiente con su propia base de datos y puerto.
rootProject.name = "costostock-microservicios"

include("ms-ofertas")   // puerto 8081: catálogo de ofertas de excedentes (CRUD)
include("ms-vouchers")  // puerto 8082: compras y vouchers de retiro (CRUD)
