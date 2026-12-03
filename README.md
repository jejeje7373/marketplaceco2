# CostoStock — Marketplace móvil de excedentes y medición de CO₂

Aplicación Android nativa (Kotlin + Jetpack Compose) para **COSTO STOCK SpA**, con **microservicios propios en Spring Boot**,
desarrollada para la asignatura **DSY1105 – Desarrollo de Aplicaciones Móviles** (Evaluaciones Parciales 4 y 5, avance EFT).

**Problemática:** en la Región de Valparaíso los comercios desechan productos de sobrestock (próximos a vencer, fin de temporada,
envase dañado). Eso es pérdida económica y emisiones de CO₂ evitables. CostoStock permite que los proveedores publiquen esos
excedentes con descuento y tiempo limitado, que los compradores los encuentren por cercanía y los retiren con un **voucher**
que muestra el **CO₂ evitado** (Ley REP N.º 20.920).

**Alcance geográfico:** solo comunas de la Región de Valparaíso. Los mapas no se pueden mover fuera de la región, y la app
y los microservicios revisan que las tiendas y los puntos de retiro estén dentro de su contorno.

---

## 1. Nombre del proyecto

**CostoStock**

---

## 2. Integrantes

| Nombre |
|---|
| Aym Cubillos |
| Lucas Sepúlveda |
| Martín Téllez |

---

## 3. Funcionalidades

### Perfiles de usuario
| Perfil | Qué puede hacer |
|---|---|
| **Comprador** | Mapa de tiendas cercanas (Google Maps), ofertas ordenadas por cercanía, filtros, perfil de cada tienda, **clima del punto de retiro (API externa)**, carrito, pago simulado, **voucher emitido por el microservicio**, marcar el voucher como retirado o **anular la compra**, calificar tiendas, botón flotante de contacto por WhatsApp (`view/components/WhatsAppFab.kt`) e impacto de CO₂ acumulado. |
| **Proveedor** | **Publicar, editar y eliminar ofertas en el microservicio** (cada cuenta `PROVEEDOR`/`PENDIENTE` corresponde 1:1 a una tienda; foto con cámara/galería, precio, stock, vigencia, punto de retiro con GPS o mapa), métricas de ventas e impacto, responder preguntas. |
| **Administrador** | Aprobar o rechazar publicaciones, **validar proveedores** y moderar preguntas (todo en los microservicios). |

### Integración con microservicios (CRUD desde la app)
| Acción en la app | Microservicio | Operación |
|---|---|---|
| Iniciar sesión | ms-usuarios | `POST /api/auth/login` (entrega un token JWT) |
| Crear una cuenta | ms-usuarios | **Crear** `POST /api/auth/registro` |
| Abrir Inicio / deslizar hacia abajo | ms-ofertas y ms-usuarios | **Leer** `GET /api/ofertas` y `GET /api/tiendas` (públicos), más `GET /api/resenas` (con sesión), y guardar en Room |
| Publicar oferta | ms-ofertas | **Crear** `POST /api/ofertas` |
| Editar oferta (lápiz en *Mi tienda*) | ms-ofertas | **Actualizar** `PUT /api/ofertas/{id}` |
| Aprobar / rechazar (administrador) | ms-ofertas | **Actualizar** `PATCH /api/ofertas/{id}/estado` |
| Eliminar oferta (basurero en *Mi tienda*) | ms-ofertas | **Eliminar** `DELETE /api/ofertas/{id}` |
| Pagar el carrito | ms-vouchers → ms-ofertas | **Crear** `POST /api/vouchers` (descuenta stock) |
| Abrir *Mis vouchers* | ms-vouchers | **Leer** `GET /api/vouchers` |
| "Ya lo retiré" | ms-vouchers | **Actualizar** `PATCH /api/vouchers/{codigo}/estado` |
| "Anular compra" | ms-vouchers → ms-ofertas | **Eliminar** `DELETE /api/vouchers/{codigo}` (repone stock) |
| Calificar una tienda después del retiro | ms-usuarios → ms-vouchers | **Crear o actualizar** `POST /api/resenas` |
| Preguntar sobre una oferta | ms-usuarios → ms-ofertas | **Crear** `POST /api/preguntas` |
| Moderar o responder una pregunta | ms-usuarios | **Actualizar** `PATCH /api/preguntas/{id}/estado` o `/respuesta` |
| Aprobar un proveedor | ms-usuarios | **Actualizar** `PATCH /api/usuarios/{id}/aprobar` |
| Rechazar un proveedor | ms-usuarios | **Eliminar** `DELETE /api/usuarios/{id}` |

**Sin conexión:** los errores de red se convierten en mensajes. Con la sesión ya iniciada, la app sigue mostrando los datos
cacheados en **Room** y avisa "Sin conexión con el servidor". El carrito y las demás pestañas del comprador también abren sin
internet usando esos datos locales y sus animaciones Lottie empaquetadas (`app/src/main/assets/`). Para iniciar sesión,
comprar, publicar, editar, calificar o preguntar sí se necesita conexión.

**Si solo se apaga `ms-usuarios`**, quien ya inició sesión puede seguir comprando, porque los otros microservicios
comprueban el token por su cuenta.

**Publicación y moderación:** una cuenta de tienda con rol `PENDIENTE` no puede publicar hasta que el administrador la valide.
Cuando ya tiene rol `PROVEEDOR`, sus ofertas nuevas se publican directamente con estado `APROBADA`. Además, el administrador
puede aprobar o rechazar ofertas en estado `PENDIENTE` (como una oferta de ejemplo inicial) o cambiar su estado.

**Calificaciones:** solo puede calificar quien compró en esa tienda y ya confirmó el retiro.

**Ubicación:** sin permiso de ubicación, o con el GPS fuera de la región, el Inicio muestra todas las ofertas vigentes
con un aviso. El radio y el orden por cercanía se usan solo con una ubicación dentro de la V Región.

### Recursos nativos
| Recurso | Uso | Permiso |
|---|---|---|
| GPS | Ofertas y tiendas cercanas; punto de retiro al publicar; CO₂ del traslado | `ACCESS_FINE/COARSE_LOCATION` |
| Cámara y galería | Foto del producto (con `FileProvider`) | `CAMERA` |
| Notificaciones y vibración | Voucher emitido y ofertas por vencer | `POST_NOTIFICATIONS`, `VIBRATE` |
| Mapas y Geocoder | Google Maps (ver tiendas, elegir la ubicación de la tienda y el punto de retiro), dirección del punto elegido y "Cómo llegar" | `INTERNET`, `ACCESS_NETWORK_STATE` |

### Formularios validados
Login, registro (RUT con dígito verificador, teléfono chileno, contraseña segura), publicar y editar oferta
(oferta < precio original, stock, vigencia, comuna de la V Región), preguntas (máx. 2), calificación y pago
(Luhn, vencimiento, CVV).

Los microservicios vuelven a validar el registro, las ofertas, las compras, las preguntas y las calificaciones. `@Valid`
revisa los datos (responde `400`) y cada *service* revisa las reglas del negocio (responde `409`). La app alinea los límites
principales con el servidor (80 caracteres en nombre/comercio, 120 en correo, 100 en dirección, 300 en respuesta y 72 bytes
UTF-8 en contraseña para BCrypt) y mantiene más estricta la descripción de oferta (300 caracteres en la app frente a 500 en
el servidor). El pago es simulado: los datos de la tarjeta se validan solo en la app y **no se envían**.

### Seguridad
1. `ms-usuarios` guarda las contraseñas con **BCrypt**. Al iniciar sesión entrega un **token JWT** firmado, que dura 24 horas
   e incluye el id, el nombre y el rol.
2. La app guarda el token (nunca la contraseña) y lo adjunta solo a rutas protegidas de los microservicios (lo omite en
   `/api/auth/login`, `/api/auth/registro`, `/api/tiendas` y nunca lo envía a Open-Meteo). Si una petición protegida
   responde HTTP `401`, cierra la sesión local.
3. Con **Spring Security**, cada microservicio revisa la firma, el vencimiento y el rol. Los permisos están en
   `seguridad/SeguridadConfig.java`.
4. Quién publica, compra, pregunta o califica **se obtiene del token**, no de lo que envía la app. Por eso nadie puede
   modificar las ofertas de otra tienda ni ver, retirar o anular el voucher de otra persona.
5. `ms-vouchers` modifica el stock al vender o anular usando `/stock/descontar` y `/stock/reponer` con un token interno
   (`SERVICIO`, vigencia de un minuto), mientras la tienda dueña actualiza sus propios datos y stock vía `PUT /api/ofertas/{id}`.
6. Una tienda sin aprobar recibe el rol `PENDIENTE` y no puede publicar. Al abrir la app o la pestaña Publicar por primera
   vez, el token se renueva y toma el rol actual.

---

## 4. Endpoints utilizados

### API externa: Open-Meteo (clima en el punto de retiro)
Pública, gratuita y sin API key. Se consume con Retrofit en `data/remote/api/ClimaApiService.kt`.

| Método | URL |
|---|---|
| GET | `https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}&current=temperature_2m,relative_humidity_2m,precipitation,weather_code,wind_speed_10m&timezone=America/Santiago` |

Se muestra en el **detalle de cada oferta** (temperatura, estado del cielo y un consejo para el retiro).
No guarda nada en Room ni toca los microservicios.

**Microservicios propios:** los endpoints que no son públicos necesitan el encabezado `Authorization: Bearer <token>`.

### Microservicio propio `ms-ofertas` (puerto 8081)
| Método | Endpoint | Descripción | Quién puede usarlo |
|---|---|---|---|
| GET | `/api/ofertas` | Lista ofertas (`?proveedorId=` tiene precedencia sobre `?estado=`; `PENDIENTE` y `RECHAZADA` solo para `ADMIN` o dueño) | Público (`APROBADA`) / Con sesión (otros estados) |
| GET | `/api/ofertas/{id}` | Detalle de una oferta | Público |
| POST | `/api/ofertas` | Publica una oferta | Tienda aprobada |
| PUT | `/api/ofertas/{id}` | Edita una oferta | Tienda dueña |
| PATCH | `/api/ofertas/{id}/estado` | Cambia el estado (`{"estado":"APROBADA"}`) | Administrador |
| PATCH | `/api/ofertas/{id}/stock/descontar` | Descuenta stock al vender | ms-vouchers |
| PATCH | `/api/ofertas/stock/reponer` | Repone el stock de varias ofertas, todas o ninguna | ms-vouchers |
| DELETE | `/api/ofertas/{id}` | Elimina una oferta | Tienda dueña |

### Microservicio propio `ms-vouchers` (puerto 8082)
| Método | Endpoint | Descripción | Quién puede usarlo |
|---|---|---|---|
| POST | `/api/vouchers` | Emite un voucher: pide los precios a ms-ofertas y descuenta el stock | Comprador |
| GET | `/api/vouchers` | El comprador ve sus compras; la tienda, vouchers filtrados a sus ítems (sin `usuarioId`); el administrador, todos | Con sesión |
| GET | `/api/vouchers/{codigo}` | Detalle de un voucher | Su dueño o el administrador |
| PATCH | `/api/vouchers/{codigo}/estado` | Marca como `RETIRADO` | Su dueño |
| DELETE | `/api/vouchers/{codigo}` | Anula la compra y devuelve el stock a ms-ofertas | Su dueño |

### Microservicio propio `ms-usuarios` (puerto 8083)
| Método | Endpoint | Descripción | Quién puede usarlo |
|---|---|---|---|
| POST | `/api/auth/registro` | Crea una cuenta de comprador o proveedor y entrega un token | Público |
| POST | `/api/auth/login` | Inicia sesión y entrega un token | Público |
| GET | `/api/auth/sesion` | Renueva el token y los datos de la cuenta | Con sesión |
| GET | `/api/tiendas` | Tiendas aprobadas, sin correo, teléfono ni RUT | Público |
| GET | `/api/usuarios/pendientes` | Proveedores por validar | Administrador |
| PATCH | `/api/usuarios/{id}/aprobar` | Aprueba un proveedor | Administrador |
| DELETE | `/api/usuarios/{id}` | Rechaza un proveedor pendiente y elimina su cuenta | Administrador |
| GET | `/api/resenas` | Calificaciones; el código del voucher aparece solo en las propias | Con sesión |
| POST | `/api/resenas` | Califica una tienda o cambia la calificación (lo comprueba con ms-vouchers) | Comprador que ya retiró |
| GET | `/api/preguntas` | Las aprobadas y las propias; el administrador ve todas | Con sesión |
| POST | `/api/preguntas` | Pregunta sobre una oferta, máximo 2 (la consulta en ms-ofertas) | Comprador |
| PATCH | `/api/preguntas/{id}/estado` | Aprueba o rechaza una pregunta pendiente | Administrador |
| PATCH | `/api/preguntas/{id}/respuesta` | Responde una pregunta aprobada | Tienda dueña de la oferta |

**Stock con operaciones simultáneas:**
- **Vender:** una sola instrucción SQL revisa y descuenta el stock para no vender más unidades de las que hay; el cliente
  envía `idempotencyKey` (UUID) ante reintentos y los fallos o tiempos de espera agotados compensan las reservas previas.
- **Editar y cambiar estado:** `PUT /api/ofertas/{id}` tiene `@Version`, que responde `409` solo si otro guardado de la
  misma oferta ocurre casi al mismo tiempo; no detecta una venta hecha mientras el formulario está abierto (ver
  *Limitaciones conocidas*). El cambio de estado (`@DynamicUpdate`) actualiza solo las columnas modificadas.
- **Anular:** se bloquea la fila del voucher (`PESSIMISTIC_WRITE`) y el stock se repone una sola vez. Si `ms-ofertas` no
  responde, el voucher se mantiene.

Errores en JSON: `400` datos inválidos, `401` sin sesión, token inválido o contraseña incorrecta, `403` sin permiso,
`404` no existe, `409` regla de negocio (por ejemplo "Solo quedan 2 unidades") y `503` otro microservicio no disponible.

Cada microservicio tiene su **propia base de datos H2**, guardada en un archivo dentro de su carpeta `data/`.
En la consola web se entra con el usuario `sa`, sin contraseña, y esta JDBC URL:

| Consola | JDBC URL |
|---|---|
| `http://localhost:8081/h2-console` | `jdbc:h2:file:./data/ofertas-db;AUTO_SERVER=TRUE` |
| `http://localhost:8082/h2-console` | `jdbc:h2:file:./data/vouchers-db;AUTO_SERVER=TRUE` |
| `http://localhost:8083/h2-console` | `jdbc:h2:file:./data/usuarios-db;AUTO_SERVER=TRUE` |

---

## 5. Pasos para ejecutar

### Requisitos
- **App:** Android Studio con soporte para AGP 9.3, Android SDK 35 y un emulador con Android 8.0 (API 26) o superior
  y servicios de Google (*Google APIs* o *Google Play*), necesarios para el mapa.
- **Microservicios:** bytecode compilado para **Java 17**; requiere un JDK 17 o superior para ejecutarlos.
- **Comandos Gradle desde terminal (pruebas, cobertura y APK release):** definir `JAVA_HOME` apuntando a un **JDK 21** (la
  carpeta `jbr` de Android Studio sirve) y la ruta del SDK en `ANDROID_HOME` o `sdk.dir` dentro de `local.properties`.

### Paso 1: levantar los microservicios
Se necesitan **los tres**. Desde la carpeta `microservicios/`, este comando los enciende juntos (en Windows usar `.\gradlew.bat` en lugar de `./gradlew`):

```bash
./gradlew bootRun --parallel
```

También se puede encender cada uno en su propia terminal, para ver sus mensajes por separado:

```bash
./gradlew :ms-ofertas:bootRun
./gradlew :ms-vouchers:bootRun
./gradlew :ms-usuarios:bootRun
```

Es normal que el avance no llegue al 100 %: están listos cuando
aparece `Started OfertasApplication`, `Started VouchersApplication` y `Started UsuariosApplication`.
Comprobar en el navegador: `http://localhost:8081/api/ofertas` y `http://localhost:8083/api/tiendas`.

**Datos de ejemplo:** la primera vez se cargan 21 ofertas, 15 cuentas, 51 calificaciones y 3 preguntas, todas ficticias.
Después, **cada vez que arranca**, `ms-ofertas` renueva las ofertas ficticias vencidas. No cambia su precio ni su stock,
no recrea las eliminadas y no modifica las de los proveedores. Se puede desactivar así (con comillas dobles compatibles
con `cmd.exe`, PowerShell y Bash):

```bash
./gradlew :ms-ofertas:bootRun --args="--costostock.demo.renovar-vencidas=false"
```

**Probar un endpoint protegido en PowerShell** (primero se obtiene el token):

```powershell
$cuenta = '{"email":"proveedor@costostock.cl","password":"Proveedor123"}'
$token = (Invoke-RestMethod -Method Post http://localhost:8083/api/auth/login -ContentType application/json -Body $cuenta).token
Invoke-RestMethod http://localhost:8082/api/vouchers -Headers @{ Authorization = "Bearer $token" }
```

**MySQL (opcional, no probado):** cada microservicio incluye `application-mysql.properties` con el usuario `root` sin
contraseña. Crea las tres bases y levanta cada servicio con el perfil `mysql` desde `microservicios/` (agrega
`--spring.datasource.password=<tu_clave>` si tu instancia tiene contraseña):

```sql
CREATE DATABASE costostock_ofertas;
CREATE DATABASE costostock_vouchers;
CREATE DATABASE costostock_usuarios;
```

```bash
./gradlew :ms-ofertas:bootRun --args="--spring.profiles.active=mysql"
./gradlew :ms-vouchers:bootRun --args="--spring.profiles.active=mysql"
./gradlew :ms-usuarios:bootRun --args="--spring.profiles.active=mysql"
```

### Paso 2: ejecutar la app
1. Abrir la carpeta raíz del proyecto en Android Studio y esperar la sincronización de Gradle.
2. Ejecutar la configuración `app` en el emulador.
3. En el emulador, fijar la ubicación en Viña del Mar (`-33.0150, -71.5502`) en *Extended controls → Location*.
   Así se ordenan por cercanía y se aplica el radio. Con otra ubicación se muestran todas, con un aviso.

Por defecto la app se conecta a los microservicios desplegados en AWS EC2 (`http://18.119.247.25`, puertos 8081, 8082 y 8083). Para apuntar a los microservicios locales desde el emulador, agregar `costostock.api.host=10.0.2.2` en `local.properties`.

**Teléfono físico (no probado):** agregar `costostock.api.host=<IP del computador>` en `local.properties` y esa IP en
`app/src/main/res/xml/network_security_config.xml`. Luego, volver a compilar la app, conectar el teléfono a la misma red
Wi-Fi y permitir esos puertos en el firewall.

**Google Maps:** la clave se inyecta mediante `manifestPlaceholders["MAPS_API_KEY"]` en `app/build.gradle.kts`, leyendo
`MAPS_API_KEY` desde `local.properties` (con clave de respaldo para entorno local).

### Cuentas de prueba (datos ficticios)
| Perfil | Correo | Contraseña |
|---|---|---|
| Comprador | comprador@costostock.cl | Comprador123 |
| Proveedor | proveedor@costostock.cl | Proveedor123 |
| Administrador | admin@costostock.cl | Admin1234 |

Tarjeta de prueba: `4242 4242 4242 4242`, vencimiento futuro (ej. `12/30`) y CVV de 3 dígitos.

### Pruebas unitarias
App (`JUnit 4 + MockK + kotlinx-coroutines-test`), **160 pruebas** desde la raíz del repositorio (en Windows usar `.\gradlew.bat`; el proyecto no utiliza `androidTest`/`ComposeTestRule` ni `Kotest`):

```bash
./gradlew testDebugUnitTest
```

Cobertura de la lógica medida (`app/build/reports/jacoco/reporteCobertura/html/index.html`): **98,5 % de líneas** (`1.852 de 1.880`, 28 no cubiertas) y **79,3 % de ramas** (`687 de 866`, 179 no cubiertas). El reporte se genera con:

```bash
./gradlew reporteCobertura
```

- **Infraestructura compartida:** fixtures en `app/src/test/java/cl/costostock/app/testutil/Datos.kt`, `MainDispatcherRule.kt` para corrutinas y la abstracción `Transaccion`.
- **Incluye:** ViewModel, Repository, errores y conversiones remotas, dominio, sesión, mappers y modelos.
- **No incluye:** pantallas y navegación, interfaces Retrofit y DTO, configuración (`RetrofitClient`,
  `AppViewModelProvider`, `CostoStockApp`), Room (base de datos, DAO, entidades, `TransaccionRoom` y `DatosDePrueba`)
  ni recursos nativos. El porcentaje corresponde a la lógica medida, no a toda la app.

Microservicios (`JUnit 5 + Mockito`), **86 pruebas**: **30** en `ms-ofertas`, **20** en `ms-vouchers` y **36** en `ms-usuarios`.
- `StockConcurrenteTest` usa una base H2 real en memoria para probar 40 compras simultáneas de una oferta con 25 unidades.
- `SeguridadTest` por servicio usa tokens firmados y H2 en memoria: en `ms-ofertas` valida roles y propiedad de ofertas;
  en `ms-vouchers` comprueba aislamiento comprador/proveedor y longitud mínima de `jwt.secreto` (>= 32 bytes); y en
  `ms-usuarios` valida moderación, preguntas/reseñas y rechazo de tokens `SERVICIO` o inválidos.

Se ejecutan desde la carpeta `microservicios/`:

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

Generar el APK firmado **desde la carpeta raíz del proyecto** (en Windows usar `.\gradlew.bat assembleRelease`):

```bash
./gradlew assembleRelease
```

El resultado queda en `app/build/outputs/apk/release/app-release.apk`; ese archivo se copia a
`entrega/CostoStock-v2.0-release.apk`. También se puede generar desde Android Studio en
*Build → Generate Signed App Bundle / APK* con la misma llave (ver `Limitaciones conocidas` sobre la inclusión de la `.jks`).

**Evidencia del APK firmado y la llave `.jks`** (imagen generada con la salida de `apksigner` y
`keytool`, sin contraseñas):

![APK firmado, verificación de la firma y llave .jks](docs/capturas/11_apk_firmado_y_jks.png)

Verificación de la firma (`apksigner verify --print-certs`), guardada en `docs/verificacion_firma.txt`:

```text
Verified using v2 scheme (APK Signature Scheme v2): true
Number of signers: 1
Signer #1 certificate DN: CN=CostoStock, OU=Desarrollo de Aplicaciones Moviles, O=Duoc UC, L=Vina del Mar, ST=Valparaiso, C=CL
Signer #1 certificate SHA-256 digest: 62bb1e545266d9642d937454ea5b76000bcbdc3be49a73b2c2c3b958d829d301
```

### Capturas de la app conectada
| Inicio sincronizado con ms-ofertas | Clima (API externa) | Voucher de ms-vouchers |
|---|---|---|
| ![Inicio sincronizado con ms-ofertas](docs/capturas/01_home_sincronizado.png) | ![Clima desde Open-Meteo en detalle de oferta](docs/capturas/02_clima_api_externa.png) | ![Voucher emitido por ms-vouchers](docs/capturas/03_voucher_microservicio.png) |

| Editar oferta (PUT) | Sin conexión con el servidor | Publicar oferta (POST) |
|---|---|---|
| ![Edición de oferta en ms-ofertas](docs/capturas/04_editar_oferta_put.png) | ![Banner de sin conexión con caché Room](docs/capturas/05_sin_conexion.png) | ![Publicación de oferta hacia ms-ofertas](docs/capturas/06_publicar_oferta_post.png) |

| Aprobar oferta (PATCH) | Voucher retirado (PATCH) | Inicio sin permiso de ubicación |
|---|---|---|
| ![Aprobación de oferta por administrador](docs/capturas/07_admin_aprueba_patch.png) | ![Voucher marcado como retirado](docs/capturas/08_voucher_retirado_patch.png) | ![Inicio sin permiso de ubicación mostrando todas las ofertas](docs/capturas/09_sin_ubicacion.png) |

| Carrito sin internet | Login rechazado por ms-usuarios (401) | El administrador aprueba una tienda (PATCH) |
|---|---|---|
| ![Carrito operativo sin conexión desde Room](docs/capturas/10_carrito_sin_internet.png) | ![Login rechazado con HTTP 401 desde ms-usuarios](docs/capturas/12_login_incorrecto_401.png) | ![Aprobación de tienda pendiente por administrador](docs/capturas/13_admin_aprueba_tienda.png) |

| La tienda aprobada aparece en el mapa | Calificar solo después del retiro | Punto fuera de la región |
|---|---|---|
| ![Tienda aprobada visible en Google Maps](docs/capturas/14_tienda_en_el_mapa.png) | ![Formulario de calificación habilitado tras retiro](docs/capturas/15_calificar_tras_retiro.png) | ![Validación geográfica de punto fuera de la Región de Valparaíso](docs/capturas/16_punto_fuera_de_region.png) |

| Gráfico con un valor por unidad |
|---|
| ![Gráfico de métricas e impacto CO2 en panel de proveedor](docs/capturas/17_grafico_metricas.png) |

---

## 7. Arquitectura

### App móvil (MVVM)
```text
app/src/main/java/cl/costostock/app/
├── CostoStockApp.kt          # AppContainer: crea BD, Retrofit y repositorios una sola vez
├── model/                    # Modelos de dominio y catálogos
├── domain/                   # Lógica pura: validaciones, CO₂, distancias, región, clima
├── data/
│   ├── local/                # Room: entidades, DAOs, mappers, datos de prueba, Transaccion
│   ├── remote/               # Retrofit: RetrofitClient, AutenticacionInterceptor, api/ (servicios), dto/, errores
│   ├── repository/           # Unen Room + Retrofit (Producto, Compra, Clima, Auth, Tienda)
│   └── session/              # SessionManager: id y token de la sesión
├── nativo/                   # GPS, cámara, notificaciones, Geocoder y "Cómo llegar"
├── viewmodel/                # Un ViewModel por pantalla con StateFlow<UiState>
├── navigation/               # Rutas y NavHost
└── view/                     # Pantallas y componentes Compose (Material 3), incluidos los mapas
```

Flujo: **View** → **ViewModel** → **Repository** → **Room** (caché local) y **Retrofit** (microservicios / API externa).

| Datos | Fuente oficial | En el teléfono (Room) |
|---|---|---|
| Ofertas | ms-ofertas | Copia |
| Compras y vouchers | ms-vouchers | Copia, más el historial de ventas de ejemplo |
| Cuentas, tiendas, calificaciones y preguntas | ms-usuarios | Copia de lo que cada perfil puede ver; las contraseñas no se guardan |
| Carrito | El teléfono | Único lugar donde se guarda |
| Clima | Open-Meteo | No se guarda |

Las pantallas leen estos datos de **Room** (esquema v4 con 8 tablas e índices únicos), menos el clima. Las escrituras,
salvo las del carrito, van primero al microservicio y, si responde bien, se guardan en Room. Las ofertas, vouchers,
tiendas y preguntas que ya no están en el servidor se borran al sincronizar (las 71 compras locales `CS-HIST-*` se conservan,
distintas de las 51 reseñas semilla en `ms-usuarios`). Si se borra una oferta, la relación `CASCADE` la elimina también del
carrito. `SplashScreen` y `PerfilScreen` comparten el mismo ViewModel de sesión, y el mapa acota la cámara con `LatLngBounds`
mientras valida coordenadas contra un polígono de 11 vértices de la Región de Valparaíso.

### Microservicios (Spring Boot 3.5, Java 17)
```text
microservicios/
├── ms-ofertas/   cl.costostock.ofertas   controller · service · repository · model · dto · exception · seguridad · config
├── ms-vouchers/  cl.costostock.vouchers  controller · service · repository · model · dto · exception · seguridad · client
└── ms-usuarios/  cl.costostock.usuarios  controller · service · repository · model · dto · exception · seguridad · client · config
```
- **controller**: recibe la petición HTTP y responde (`@RestController`).
- **service**: reglas de negocio (`@Service`, `@Transactional`).
- **repository**: acceso a la base de datos con Spring Data JPA.
- **model**: entidades JPA (`Oferta`, `Voucher`, `VoucherItem`, `Usuario`, `Resena`, `Pregunta`).
- **dto**: lo que entra y sale por la API, con validaciones `@Valid`.
- **seguridad**: permisos y comprobación del token. Además, `ms-usuarios` crea los tokens de las personas y `ms-vouchers`,
  el token interno.
- **client**: comunicación por HTTP. `ms-vouchers` llama a `ms-ofertas`; `ms-usuarios` llama a `ms-ofertas` y `ms-vouchers`.
- **config**: datos de ejemplo.

**Cálculo de CO₂ (valores ficticios):** cada categoría evita una cantidad fija por unidad (`app/src/main/java/cl/costostock/app/domain/co2/Co2Calculator.kt`):
por ejemplo, 2,5 kg en Alimentos, 30 kg en Tecnología y 2,0 kg en Otros. En `CheckoutScreen`, la app estima el traslado en
línea recta hacia el punto de retiro del primer ítem del carrito (`0,12 kg/km`, o `3,5 km` si no hay ubicación) y muestra el
**balance neto** (`co2Neto >= 0`), mientras que el voucher guardado en `ms-vouchers` registra el **CO₂ bruto** evitado por los productos.

---

## 8. Decisiones, alcance y limitaciones

### Decisiones
| Decisión | Por qué | Alternativa rechazada y compromiso |
|---|---|---|
| Tres microservicios | Ofertas, compras y usuarios son dominios independientes con su propia BD | Un solo monolito es más simple de desplegar, pero no cumple el desacoplamiento por servicio pedido en la pauta |
| Token JWT | Cada servicio verifica la firma sin consultar a `ms-usuarios` en cada llamada | Sesiones en memoria o BD obligan estado compartido o llamadas internas constantes, aunque permiten revocación inmediata |
| Compensación síncrona + `idempotencyKey` | Resuelve venta/anulación multi-servicio con HTTP directo y reversión si falla un paso | Un broker o patrón Outbox da entrega garantizada asíncrona, pero agrega infraestructura fuera del alcance académico |
| Google Maps unificado | Estandariza mapas y selector de coordenadas en un único motor Compose | Se eliminó `osmdroid` (`MapaTiendas.kt`) para evitar dos motores, caché paralelo y peso innecesario en el APK |

### Fuera del alcance
Pagos reales, cambio de contraseña, publicación en internet (con HTTPS), paginación de listados y despacho a domicilio.

### Limitaciones conocidas
- **Edición concurrente de ofertas:** si alguien compra mientras la tienda tiene abierto el formulario de edición, al guardar, el stock del formulario reemplaza al actual y esa venta deja de estar descontada (probado: stock 25 → compra de 3 → 22 → la tienda guarda → vuelve a 25, con HTTP `200`). `@Version` no lo detecta por dos razones: el descuento de stock es un `UPDATE` directo que no cambia `version`, y la app lee `version` justo antes de guardar y no al abrir el formulario. Para corregirlo, la app debería enviar la versión leída al abrir el formulario y el descuento debería incrementar `version` (o el stock editarse como ajuste: +N / −N).
- **Fallos parciales en venta/anulación:** mitigado con `idempotencyKey` en `POST /api/vouchers`, verificación fuera de `@Transactional` y compensación de descuentos ante timeouts; un fallo durante la compensación queda registrado en log para revisión manual.
- **Exposición de JWT:** mitigado con expiración a 24 h, verificación de roles humanos en endpoints de usuario y validación de `jwt.secreto` (>= 32 bytes) configurable vía `JWT_SECRETO`; falta lista de revocación para invalidar tokens antes de expirar.
- **Red local y consola H2:** HTTP sin cifrar permitido solo a direcciones de `network_security_config.xml`; H2 usa archivo local sin réplica y consola de desarrollo sin clave adicional.
- **Llave de firma `.jks` y API key de Maps:** `MAPS_API_KEY` se inyecta desde `local.properties` y debe restringirse en Google Cloud por paquete `cl.costostock.app` + SHA-1; `.jks` y `keystore.properties` se mantienen en el repositorio por exigencia de entrega, al igual que `isMinifyEnabled = false` en `release`.
- **Fotos y WhatsApp:** las imágenes locales viven en el dispositivo que publicó la oferta (otros dispositivos ven un marcador vacío); `view/components/WhatsAppFab.kt` usa un número de ejemplo y debe reemplazarse antes de producción.
- **Direcciones sugeridas y caché Room:** lista fija de 10 direcciones con coordenadas asociadas sin Google Places, editable a mano o por mapa; un cambio de versión en Room recrea la caché local y el carrito.

---

## 9. Tecnologías
Kotlin · Jetpack Compose · Material 3 · MVVM · StateFlow · Navigation Compose · Room (KSP) · **Retrofit + Gson + OkHttp** ·
Coil · Google Maps Compose · Lottie · Coroutines · **JUnit 4 (app) + MockK + kotlinx-coroutines-test** · JaCoCo ·
**Spring Boot 3.5 (Web, Data JPA, Validation, Security con OAuth2 Resource Server JWT)** · BCrypt · H2 · **JUnit 5 + Mockito**
