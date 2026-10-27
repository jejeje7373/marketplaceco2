# CostoStock — Marketplace móvil de excedentes y medición de CO₂

Aplicación Android nativa (Kotlin + Jetpack Compose) para **COSTO STOCK SpA**, desarrollada para la asignatura
**DSY1105 – Desarrollo de Aplicaciones Móviles** (Evaluación Parcial 2).

Permite reintroducir al mercado productos de sobrestock (próximos a vencer o fin de temporada) en la **V Región de Valparaíso**: los proveedores
publican ofertas con stock y tiempo limitado, los compradores las encuentran por cercanía, pagan con una pasarela
simulada y reciben un **voucher de retiro con el desglose del CO₂ evitado** (Ley REP N.º 20.920).

**Alcance geográfico:** la app opera solo en comunas de la Región de Valparaíso. El mapa no deja salir de la región,
las publicaciones solo admiten comunas de la V Región y un punto de retiro por GPS fuera de ella se rechaza.

## Integrantes

| Nombre | Rol en el equipo |
|---|---|
| _Nombre Apellido 1_ | _completar_ |
| _Nombre Apellido 2_ | _completar_ |

Planificación en Trello: _pegar aquí el enlace al tablero_

## Funcionalidades implementadas

### Perfiles de usuario
| Perfil | Qué puede hacer |
|---|---|
| **Comprador** | Ver un **mapa interactivo de tiendas** cercanas (se mueve y se toca cada tienda), ver primero las tiendas y ofertas más cercanas según su ubicación, filtrar por categoría/comuna/búsqueda, abrir el **perfil de cada tienda** (estrellas, ventas, CO₂ evitado y catálogo con precios), ver contador regresivo y stock, hacer hasta **2 preguntas por producto** (se publican tras la moderación), agregar al carrito, pagar (simulado), recibir voucher, **calificar la tienda con estrellas** y ver su impacto acumulado de CO₂. |
| **Proveedor** | Publicar excedentes (foto con cámara/galería, precio original vs oferta, stock, ventana de vigencia, punto de retiro con GPS), ver métricas de ventas e impacto ambiental, responder preguntas. |
| **Administrador** | Validar proveedores nuevos, aprobar/rechazar publicaciones y **moderar las preguntas** de los compradores antes de que sean visibles. |

### Pantallas (navegación con Navigation Compose)
Splash animado → Login / Registro → según el rol:
- Comprador: Ofertas (Home con mapa de tiendas) · Perfil de tienda · Detalle · Carrito · Pago · Voucher (con calificación) · Mis vouchers e impacto · Perfil
- Proveedor: Mi tienda (métricas) · Publicar · Ofertas · Detalle (responder preguntas) · Perfil
- Administrador: Aprobaciones (ofertas / tiendas / preguntas) · Ofertas · Perfil

### Formularios validados (ícono + mensaje por campo)
| Formulario | Validaciones |
|---|---|
| Login | correo con formato válido, contraseña obligatoria, error de credenciales |
| Registro | nombre (solo letras), correo único, teléfono chileno, contraseña segura (8+, mayúscula, número) con barra de fortaleza, confirmación, **RUT con dígito verificador**, nombre comercial, dirección y comuna de la V Región (proveedor), aceptación Ley 19.628 |
| Publicar producto | nombre, descripción (10–300), categoría, precio original, **oferta < original**, stock (1–9.999), vigencia (1–720 h), dirección con numeración, **comuna de la V Región**, punto GPS dentro de la región, foto obligatoria |
| Pregunta al vendedor | 5–200 caracteres, **máximo 2 por producto**; queda en revisión hasta que el administrador la aprueba |
| Calificación de la tienda | 1 a 5 estrellas, una por compra y tienda |
| Pago simulado | titular, número de tarjeta (16 dígitos + **algoritmo de Luhn**), vencimiento MM/AA no vencido, CVV |
| Cantidad a comprar | entre 1 y el stock disponible |

Cada campo muestra: ícono descriptivo, borde rojo/verde, ícono de error/válido y mensaje animado bajo el campo.
Al enviar un formulario con errores, la tarjeta se **sacude** como retroalimentación.

### Animaciones
- Splash con logo que aparece con rebote (spring) y hoja que oscila.
- Transiciones deslizantes entre pantallas y entre pestañas del administrador.
- Mensajes de error que aparecen/desaparecen (`AnimatedVisibility`) e íconos de estado con `Crossfade`.
- Sacudida del formulario al enviar con errores.
- Contador regresivo que **parpadea en rojo** cuando queda menos de 1 hora.
- Mapa que se desplaza con animación hasta el usuario o la tienda tocada; el pin seleccionado cambia de color y tamaño.
- Tarjeta de la tienda seleccionada que entra con `AnimatedContent`; barras de estrellas animadas en el perfil de la tienda; estrellas que rebotan al calificar.
- Rebote del carrito y del botón al agregar productos; reordenamiento animado de la grilla (`animateItem`).
- Totales del carrito con conteo animado; botón con indicador de carga durante el pago.
- Voucher con check de éxito y conteo animado de los kg de CO₂ evitados.

### Recursos nativos del dispositivo
| Recurso | Uso | Permiso |
|---|---|---|
| **GPS / ubicación** | Al entrar se pide la ubicación para mostrar primero las tiendas y ofertas más cercanas, centrar el mapa y fijar el punto de retiro al publicar | `ACCESS_FINE/COARSE_LOCATION` (solicitado en tiempo de ejecución) |
| **Cámara** | Fotografiar el producto al publicarlo (archivo compartido vía `FileProvider`) | `CAMERA` (en tiempo de ejecución) |
| **Galería** | Elegir una foto existente con el selector del sistema | no requiere permiso |
| **Notificaciones** | Aviso de voucher emitido y de ofertas del carrito por vencer | `POST_NOTIFICATIONS` (Android 13+) |
| **Vibración** | Retroalimentación háptica al confirmar la compra | `VIBRATE` |
| **Mapa interactivo** | Mapa de OpenStreetMap (osmdroid, sin API key) con las tiendas de la V Región | `INTERNET`, `ACCESS_NETWORK_STATE` |
| **Mapas (intent)** | Botón “Cómo llegar” a la tienda o al punto de retiro | — |

Si el usuario niega un permiso, la app sigue funcionando y muestra un mensaje explicativo.

### Persistencia local (Room / SQLite)
Tablas: `usuarios` (incluye la ubicación de cada tienda), `productos`, `carrito`, `compras`, `compra_items`, `preguntas` (con estado de moderación) y `resenas` (estrellas por compra).
La sesión se guarda en `SharedPreferences` (solo el id del usuario). El esquema de la base de datos se exporta en `app/schemas/`.

### Privacidad (Ley 19.628 y Ley 21.719)
- Todos los datos de prueba son **ficticios**.
- Contraseñas guardadas con hash SHA-256 + salt, nunca en texto plano.
- La ubicación del usuario solo se usa en memoria para calcular distancias; no se guarda.
- Del pago solo se guardan los **últimos 4 dígitos** de la tarjeta (pasarela simulada).
- La base de datos y la sesión se excluyen del respaldo en la nube (`data_extraction_rules.xml`).

## Arquitectura (MVVM)

```
app/src/main/java/cl/costostock/app/
├── CostoStockApp.kt          # Application + AppContainer (inyección de dependencias simple)
├── MainActivity.kt
├── model/                    # Modelos de dominio (Producto, Usuario, Compra…) y catálogos
├── domain/
│   ├── validation/           # Validators + CampoForm: reglas de validación desacopladas de la UI
│   ├── co2/                  # Co2Calculator: módulo simulado de cálculo de emisiones
│   ├── Geo.kt                # Distancia entre coordenadas (Haversine)
│   └── RegionValparaiso.kt   # Contorno de la V Región: alcance geográfico del proyecto
├── data/
│   ├── local/                # Room: AppDatabase, entidades, DAOs, mappers y datos de prueba
│   ├── repository/           # AuthRepository, ProductoRepository, CompraRepository, TiendaRepository
│   └── session/              # SessionManager y PasswordHasher
├── nativo/                   # UbicacionHelper, FotoHelper, NotificacionHelper, Mapas (cómo llegar)
├── viewmodel/                # Un ViewModel por pantalla, expone StateFlow<UiState>
├── navigation/               # Rutas y NavHost con barra inferior según el rol
└── view/
    ├── components/           # Componentes reutilizables (CampoValidado, MapaTiendas, Estrellas…)
    ├── screens/              # Pantallas
    └── theme/                # Colores, tipografía y tema Material 3
```

Flujo: **View (Compose)** → eventos → **ViewModel** (valida con `Validators`, actualiza `StateFlow`) →
**Repository** → **Room**. La vista solo observa el estado; no contiene reglas de negocio.

## Cuentas de prueba

| Perfil | Correo | Contraseña |
|---|---|---|
| Comprador | comprador@costostock.cl | Comprador123 |
| Proveedor | proveedor@costostock.cl | Proveedor123 |
| Otras tiendas | techzone@, bodegapuerto@, casadeco@, outlet@, mascotas@, frutos@costostock.cl | Proveedor123 |
| Administrador | admin@costostock.cl | Admin1234 |

En la pantalla de login hay botones para rellenar estas cuentas. También existe un proveedor pendiente
(`petworld@costostock.cl`), una publicación pendiente y dos preguntas por moderar para probar el panel del administrador.
Las 7 tiendas aprobadas están en Viña del Mar, Valparaíso, Quilpué, Concón, Villa Alemana y Quillota, con un historial
ficticio de ventas y calificaciones.

**Tarjeta de prueba** para el pago simulado: `4242 4242 4242 4242`, cualquier vencimiento futuro y CVV de 3 dígitos.

## Cómo ejecutar

1. Clonar el repositorio:
   ```bash
   git clone https://github.com/jejeje7373/marketplaceco2.git
   ```
2. Abrir la carpeta en **Android Studio** (versión con soporte para AGP 9.3) y esperar la sincronización de Gradle.
3. Ejecutar la configuración `app` en un emulador o dispositivo con **Android 8.0 (API 26)** o superior.
4. En el emulador, definir una ubicación dentro de la V Región (por ejemplo Viña del Mar: -33.0150, -71.5502) en
   *Extended controls → Location* para ver las tiendas más cercanas. El mapa necesita conexión a internet.

Tests unitarios (validaciones, límites de la V Región y cálculo de CO₂):
```bash
./gradlew testDebugUnitTest
```

## Tecnologías
Kotlin · Jetpack Compose · Material 3 · MVVM · StateFlow · Navigation Compose · Room (KSP) · Coil · osmdroid (OpenStreetMap) · Coroutines

## Pendiente para la Evaluación Final Transversal
- Conexión remota con Retrofit a los microservicios Spring Boot (sincronizar promociones con la web).
- APK firmado en modo release.
