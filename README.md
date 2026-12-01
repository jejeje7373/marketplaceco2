# CostoStock — Marketplace móvil de excedentes y medición de CO₂

Aplicación Android nativa (Kotlin + Jetpack Compose) para **COSTO STOCK SpA**, con **microservicios propios en Spring Boot**,
desarrollada para la asignatura **DSY1105 – Desarrollo de Aplicaciones Móviles** (Evaluaciones Parciales 4 y 5, avance EFT).

**Problemática:** en la Región de Valparaíso los comercios desechan productos de sobrestock (próximos a vencer, fin de temporada,
envase dañado). Eso es pérdida económica y emisiones de CO₂ evitables. CostoStock permite que los proveedores publiquen esos
excedentes con descuento y tiempo limitado, que los compradores los encuentren por cercanía y los retiren con un **voucher**
que muestra el **CO₂ evitado** (Ley REP N.º 20.920).

**Alcance geográfico:** solo comunas de la Región de Valparaíso (mapa, publicaciones y punto de retiro se validan contra la región).

---

## 1. Nombre del proyecto

**CostoStock** — *"Nada se pierde, todos ganamos"*

## 2. Integrantes

| Nombre |
|---|
| Aym Cubillos |
| Lucas Sepúlveda |
| Martín Téllez |

Planificación en Trello: _pegar aquí el enlace al tablero_

---

## 3. Funcionalidades

### Perfiles de usuario
| Perfil | Qué puede hacer |
|---|---|
| **Comprador** | Mapa de tiendas cercanas (Google Maps), ofertas ordenadas por cercanía, filtros, perfil de cada tienda, **clima del punto de retiro (API externa)**, carrito, pago simulado, **voucher emitido por el microservicio**, marcar el voucher como retirado o **anular la compra**, calificar tiendas e impacto de CO₂ acumulado. |
| **Proveedor** | **Publicar, editar y eliminar ofertas en el microservicio** (foto con cámara/galería, precio, stock, vigencia, punto de retiro con GPS o mapa), métricas de ventas e impacto, responder preguntas. |
| **Administrador** | Aprobar/rechazar publicaciones (**PATCH al microservicio**), validar proveedores y moderar preguntas. |

### Integración con microservicios (CRUD desde la app)
| Acción en la app | Microservicio | Operación |
|---|---|---|
| Abrir Inicio / deslizar hacia abajo | ms-ofertas | **Leer** `GET /api/ofertas` y guardar en Room |
| Publicar oferta | ms-ofertas | **Crear** `POST /api/ofertas` |
| Editar oferta (lápiz en *Mi tienda*) | ms-ofertas | **Actualizar** `PUT /api/ofertas/{id}` |
| Aprobar / rechazar (administrador) | ms-ofertas | **Actualizar** `PATCH /api/ofertas/{id}/estado` |
| Eliminar oferta (basurero en *Mi tienda*) | ms-ofertas | **Eliminar** `DELETE /api/ofertas/{id}` |
| Pagar el carrito | ms-vouchers → ms-ofertas | **Crear** `POST /api/vouchers` (descuenta stock) |
| Abrir *Mis vouchers* | ms-vouchers | **Leer** `GET /api/vouchers?usuarioId=` |
| "Ya lo retiré" | ms-vouchers | **Actualizar** `PATCH /api/vouchers/{codigo}/estado` |
| "Anular compra" | ms-vouchers → ms-ofertas | **Eliminar** `DELETE /api/vouchers/{codigo}` (repone stock) |

Si los microservicios no responden, la app **no se cae**: sigue mostrando lo guardado en Room y avisa
"Sin conexión con el servidor". El carrito y las demás pestañas también abren sin internet, porque las animaciones
de sus íconos vienen dentro de la app. Comprar, publicar o editar sí necesita conexión con los microservicios.

**Publicación y moderación:** las ofertas que publica la app quedan aprobadas de inmediato para aparecer en el mapa.
El administrador aprueba o rechaza las que estén pendientes (hay una de ejemplo).

**Ubicación:** sin permiso de ubicación, o con el GPS fuera de la región, el Inicio muestra todas las ofertas vigentes
con un aviso. El radio y el orden por cercanía se usan solo con una ubicación dentro de la V Región.

### Recursos nativos
| Recurso | Uso | Permiso |
|---|---|---|
| GPS | Ofertas y tiendas cercanas; punto de retiro al publicar; CO₂ del traslado | `ACCESS_FINE/COARSE_LOCATION` |
| Cámara y galería | Foto del producto (con `FileProvider`) | `CAMERA` |
| Notificaciones y vibración | Voucher emitido y ofertas por vencer | `POST_NOTIFICATIONS`, `VIBRATE` |
| Mapas | Google Maps (ver tiendas y elegir el punto de retiro); "Cómo llegar" | `INTERNET` |

### Formularios validados
Login, registro (RUT con dígito verificador, teléfono chileno, contraseña segura), publicar y editar oferta
(oferta < precio original, stock, vigencia, comuna de la V Región), preguntas (máx. 2), calificación y pago
(Luhn, vencimiento, CVV). El microservicio vuelve a validar con `@Valid` y responde un mensaje claro.

---

## 4. Endpoints utilizados

### API externa: Open-Meteo (clima en el punto de retiro)
Pública, gratuita y sin API key. Se consume con Retrofit en `data/remote/api/ClimaApiService.kt`.

| Método | URL |
|---|---|
| GET | `https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}&current=temperature_2m,relative_humidity_2m,precipitation,weather_code,wind_speed_10m&timezone=America/Santiago` |

Se muestra en el **detalle de cada oferta** (temperatura, estado del cielo y un consejo para el retiro).
No guarda nada en Room ni toca los microservicios.

### Microservicio propio `ms-ofertas` (puerto 8081)
| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/ofertas` | Lista todas (filtros opcionales `?estado=` y `?proveedorId=`) |
| GET | `/api/ofertas/{id}` | Detalle de una oferta |
| POST | `/api/ofertas` | Publica una oferta (valida con `@Valid`) |
| PUT | `/api/ofertas/{id}` | Edita una oferta |
| PATCH | `/api/ofertas/{id}/estado` | Aprueba o rechaza (`{"estado":"APROBADA"}`) |
| PATCH | `/api/ofertas/{id}/stock/descontar` | Descuenta stock (lo usa ms-vouchers) |
| PATCH | `/api/ofertas/stock/reponer` | Repone el stock de varias ofertas, todas o ninguna (lo usa ms-vouchers) |
| DELETE | `/api/ofertas/{id}` | Elimina una oferta |

### Microservicio propio `ms-vouchers` (puerto 8082)
| Método | Endpoint | Descripción |
|---|---|---|
| POST | `/api/vouchers` | Emite un voucher: pide los precios a ms-ofertas y descuenta el stock |
| GET | `/api/vouchers?usuarioId={id}` | Vouchers de un comprador (o `?proveedorId=` para una tienda) |
| GET | `/api/vouchers/{codigo}` | Detalle de un voucher |
| PATCH | `/api/vouchers/{codigo}/estado` | Marca como `RETIRADO` |
| DELETE | `/api/vouchers/{codigo}` | Anula la compra y devuelve el stock a ms-ofertas |

**Stock con operaciones simultáneas:**
- **Vender:** una sola instrucción SQL revisa y descuenta el stock, para no vender más unidades de las que hay.
- **Cambiar el estado:** con `@DynamicUpdate` se guardan solo las columnas que cambiaron y no se sobrescribe el stock.
- **Anular:** se bloquea la fila del voucher y el stock se repone una sola vez. Si `ms-ofertas` no responde, el
  voucher se mantiene.
- **Limitación conocida:** si se pierde la respuesta de `ms-ofertas`, un reintento podría repetir el cambio de stock.

**Validaciones del servidor:** comuna y coordenadas dentro de la V Región, vencimiento futuro en las ofertas nuevas y
límites de texto, precio y stock.

Errores en JSON: `400` datos inválidos, `404` no existe, `409` regla de negocio (por ejemplo "Solo quedan 2 unidades"),
`503` ms-ofertas no disponible.

Cada microservicio tiene su **propia base de datos H2** guardada en archivo (`ms-ofertas/data/`, `ms-vouchers/data/`),
con consola web en `http://localhost:8081/h2-console` y `http://localhost:8082/h2-console`
(usuario `sa`, sin contraseña). También incluyen un perfil opcional para MySQL (`application-mysql.properties`).

---

## 5. Pasos para ejecutar

### Requisitos
- Android Studio (con soporte para AGP 9.3) y un emulador con Android 8.0 (API 26) o superior.
- JDK 17 o superior para los microservicios (sirve el que trae Android Studio).

### Paso 1: levantar los microservicios
En una terminal, desde la carpeta `microservicios/`:

```bash
./gradlew :ms-ofertas:bootRun
```

En otra terminal:

```bash
./gradlew :ms-vouchers:bootRun
```

En Windows (cmd) se usa `gradlew.bat` en vez de `./gradlew`. La primera vez se cargan las 21 ofertas ficticias.
Después, **cada vez que arranca** `ms-ofertas` renueva las ofertas ficticias vencidas (no cambia su precio ni su stock,
no recrea las eliminadas y no toca las de los proveedores). Se desactiva con `costostock.demo.renovar-vencidas=false`.
Comprobar en el navegador: `http://localhost:8081/api/ofertas`.

### Paso 2: ejecutar la app
1. Abrir la carpeta raíz del proyecto en Android Studio y esperar la sincronización de Gradle.
2. Ejecutar la configuración `app` en el emulador.
3. En el emulador, fijar la ubicación en Viña del Mar (`-33.0150, -71.5502`) en *Extended controls → Location*.
   Así se ordenan por cercanía y se aplica el radio. Con otra ubicación se muestran todas, con un aviso.

La app se conecta a `http://10.0.2.2:8081` y `:8082` (10.0.2.2 es el computador visto desde el emulador).
**Teléfono físico:** agregar `costostock.api.host=<IP del computador>` en `local.properties` y esa IP en
`app/src/main/res/xml/network_security_config.xml`, con el teléfono en la misma red Wi-Fi.

### Cuentas de prueba (datos ficticios)
| Perfil | Correo | Contraseña |
|---|---|---|
| Comprador | comprador@costostock.cl | Comprador123 |
| Proveedor | proveedor@costostock.cl | Proveedor123 |
| Administrador | admin@costostock.cl | Admin1234 |

Tarjeta de prueba: `4242 4242 4242 4242`, vencimiento futuro (ej. `12/30`) y CVV de 3 dígitos.

### Pruebas unitarias
App (JUnit + MockK + kotlinx-coroutines-test), 132 pruebas:

```bash
./gradlew testDebugUnitTest
```

Cobertura de la lógica medida: **98,3 % de líneas** (1.713 de 1.742) y 77,0 % de ramas (596 de 774).

```bash
./gradlew reporteCobertura
```

El reporte queda en `app/build/reports/jacoco/reporteCobertura/html/index.html`.

- **Incluye:** ViewModel, Repository, errores y conversiones remotas, dominio, sesión, mappers y modelos.
- **No incluye:** pantallas y navegación, interfaces Retrofit y DTO, configuración (`RetrofitClient`,
  `AppViewModelProvider`, `CostoStockApp`), Room (base de datos, DAO, entidades, `TransaccionRoom` y `DatosDePrueba`)
  ni recursos nativos. El porcentaje corresponde a la lógica medida, no a toda la app.

Microservicios (JUnit 5 + Mockito), 30 pruebas. `StockConcurrenteTest` usa una base H2 real en memoria para probar
40 compras simultáneas de una oferta con 25 unidades. Se ejecutan desde la carpeta `microservicios/`:

```bash
./gradlew test
```

---

## 6. APK firmado y llave (.jks)

| Archivo | Ubicación |
|---|---|
| APK firmado (release) | `entrega/CostoStock-v2.0-release.apk` |
| Llave de firma | `keystore/costostock-release.jks` (alias `costostock`) |
| Configuración de firma | `keystore.properties` + `signingConfigs` en `app/build.gradle.kts` |

Generar el APK firmado:

```bash
./gradlew assembleRelease
```

El resultado queda en `app/build/outputs/apk/release/app-release.apk`. También se puede generar desde Android Studio en
*Build → Generate Signed App Bundle / APK* con la misma llave.

Verificación de la firma (`apksigner verify --print-certs`), guardada en `docs/verificacion_firma.txt`:

```
Verified using v2 scheme (APK Signature Scheme v2): true
Number of signers: 1
Signer #1 certificate DN: CN=CostoStock, OU=Desarrollo de Aplicaciones Moviles, O=Duoc UC, L=Vina del Mar, ST=Valparaiso, C=CL
Signer #1 certificate SHA-256 digest: 62bb1e545266d9642d937454ea5b76000bcbdc3be49a73b2c2c3b958d829d301
```

> La llave y sus contraseñas se suben al repositorio porque la pauta lo pide. En una app real nunca se publican.

### Capturas de la app conectada
| Inicio sincronizado con ms-ofertas | Clima (API externa) | Voucher de ms-vouchers |
|---|---|---|
| ![](docs/capturas/01_home_sincronizado.png) | ![](docs/capturas/02_clima_api_externa.png) | ![](docs/capturas/03_voucher_microservicio.png) |

| Publicar oferta (POST) | Editar oferta (PUT) | Aprobar oferta (PATCH) |
|---|---|---|
| ![](docs/capturas/06_publicar_oferta_post.png) | ![](docs/capturas/04_editar_oferta_put.png) | ![](docs/capturas/07_admin_aprueba_patch.png) |

| Voucher retirado (PATCH) | Sin conexión con el servidor |
|---|---|
| ![](docs/capturas/08_voucher_retirado_patch.png) | ![](docs/capturas/05_sin_conexion.png) |

| Inicio sin permiso de ubicación | Carrito sin internet |
|---|---|
| ![](docs/capturas/09_sin_ubicacion.png) | ![](docs/capturas/10_carrito_sin_internet.png) |

---

## Arquitectura

### App móvil (MVVM)
```
app/src/main/java/cl/costostock/app/
├── CostoStockApp.kt          # AppContainer: crea BD, Retrofit y repositorios una sola vez
├── model/                    # Modelos de dominio y catálogos
├── domain/                   # Lógica pura: validaciones, CO₂, distancias, región, clima
├── data/
│   ├── local/                # Room: entidades, DAOs, mappers, datos de prueba, Transaccion
│   ├── remote/               # Retrofit: RetrofitClient, api/ (servicios), dto/, ErroresRemotos
│   ├── repository/           # Unen Room + Retrofit (Producto, Compra, Clima, Auth, Tienda)
│   └── session/              # SessionManager y PasswordHasher
├── nativo/                   # GPS, cámara, notificaciones, mapas
├── viewmodel/                # Un ViewModel por pantalla con StateFlow<UiState>
├── navigation/               # Rutas y NavHost
└── view/                     # Pantallas y componentes Compose (Material 3)
```

Flujo: **View** → **ViewModel** → **Repository** → **Room** (caché local) y **Retrofit** (microservicios / API externa).
Las pantallas siempre leen de Room; las escrituras van primero al microservicio y luego se guardan en Room.

### Microservicios (Spring Boot 3.5, Java 17)
```
microservicios/
├── ms-ofertas/   cl.costostock.ofertas   controller · service · repository · model · dto · exception · config
└── ms-vouchers/  cl.costostock.vouchers  controller · service · repository · model · dto · exception · client
```
- **controller**: recibe la petición HTTP y responde (`@RestController`).
- **service**: reglas de negocio (`@Service`, `@Transactional`).
- **repository**: acceso a la base de datos con Spring Data JPA.
- **model**: entidades JPA (`Oferta`, `Voucher`, `VoucherItem`).
- **dto**: lo que entra y sale por la API, con validaciones `@Valid`.
- **client** (ms-vouchers): `OfertasClient`, que llama por HTTP a ms-ofertas (comunicación entre microservicios).

## Tecnologías
Kotlin · Jetpack Compose · Material 3 · MVVM · StateFlow · Navigation Compose · Room · **Retrofit + Gson + OkHttp** ·
Coil · Google Maps Compose · Lottie · Coroutines · JUnit · **MockK** · JaCoCo ·
**Spring Boot 3.5 (Web, Data JPA, Validation)** · H2 · Mockito
