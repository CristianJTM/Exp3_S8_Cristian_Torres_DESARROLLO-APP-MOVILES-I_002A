# PizzeriaApp

Aplicación Android (Kotlin + Jetpack Compose) de la **Semana 9 (Evaluación
Final Transversal)**: sobre la base MVVM con repositorios reactivos de la
semana 7 y los componentes de Android de la semana 8, se incorporan
autenticación de empleados con recuperación por pregunta de seguridad, CRUD
completo de clientes y pedidos (con cancelación lógica), filtrado/ordenamiento
y las transiciones animadas correspondientes.

## Estado

Semana 9: la app viene de 8 semanas de desarrollo incremental. Se mantienen
intactas la arquitectura MVVM + repositorios (`StateFlow`), las animaciones,
la navegación interna, la máquina de estados de `Pedido`, las notificaciones
(Service + WorkManager), el Content Provider de solo lectura, el monitor de
conectividad y los tres tipos de Intent. El trabajo nuevo de esta semana es:

- **Autenticación**: entidad `Empleado` (separada de `Cliente`/`Usuario`),
  contraseña almacenada como hash SHA-256, `EmpleadoRepositorio`, flujo de
  login y recuperación por pregunta de seguridad. `AppPizzeria` es el
  composable raíz que actúa como puerta de acceso antes del `ResumenScreen`.
- **CRUD completo de Cliente**: identificador estable (`Cliente.id`), edición
  y eliminación desde `ClientesViewModel`/`PantallaClientes`.
- **CRUD completo de Pedido**: la eliminación se implementa como cancelación
  lógica mediante el estado terminal `EstadoPedido.CANCELADO`, conservando el
  historial y mostrando una sección “Cancelados”.
- **Filtrado y ordenamiento**: en `Clientes` por texto (nombre/zona) y orden
  alfabético A-Z/Z-A; en `Pedidos` por estado + rango de fechas (`desde`/`hasta`)
  y orden por fecha o total. El cálculo se memoiza en el ViewModel con
  `combine`, nunca en el composable.
- **Animaciones**: la pantalla de login/recuperación usa
  `AnimatedContent` con `fadeIn/fadeOut(tween(300))` y el cambio entre
  autenticación y la app principal usa `Crossfade` con el mismo timing.

Como evolución previa, los repositorios exponen su estado con `StateFlow` y los
ViewModels lo observan: se eliminaron los refrescos manuales (`actualizar()`)
y el callback `alCambiarDatos`.

Tras la retroalimentación de la semana 8 se mantienen las mejoras de robustez:
el Content Provider valida columnas y parámetros de consulta, la detección de
conectividad usa `ConnectivityManager.NetworkCallback`, las notificaciones se
coordinan a nivel de aplicación (Service en primer plano y WorkManager en
segundo plano) y los componentes nativos de `:app` están organizados en
paquetes por responsabilidad.

## Patrón MVVM aplicado

| Componente | Dónde vive | Qué contiene |
|---|---|---|
| **Model** | `:datos` + `:repositorio` | Entidades de dominio, lógica de negocio (`:datos`) y la abstracción de acceso a datos vía interfaces (`:repositorio`) |
| **ViewModel** | `:ui/viewmodel/` | `AutenticacionViewModel`, `MainViewModel`, `RegistroViewModel`, `ConsultaViewModel`, `ClientesViewModel`, `PedidosViewModel`, `SeguimientoViewModel`, `NavegacionViewModel` |
| **View** | `:ui/pantallas/`, `:ui/componentes/` y raíz `AppPizzeria` | Composables de Jetpack Compose (`PantallaAutenticacion`, `AppPizzeria`, pantallas de resumen/clientes/productos/pedidos/seguimiento), sin lógica de negocio |

## Estructura modular

```
PizzeriaApp/
├── app/          # :app — host + componentes Android (Activities, Services, Providers, Connectivity, Intents, Notifications)
├── utilidades/   # :utilidades — Kotlin/JVM puro
├── datos/        # :datos — Kotlin/JVM puro (entidades + lógica de negocio)
├── repositorio/  # :repositorio — Kotlin/JVM puro (interfaces + implementaciones)
└── ui/           # :ui — Android library con Compose (Views + ViewModels)
```

Dependencias reales entre módulos:

```
:app → :ui → :repositorio → :datos → :utilidades
              └──────────────→ :utilidades   (formateo, validaciones y seguridad)
```

`:ui` declara `api(project(":repositorio"))` y `implementation(project(":utilidades"))`.
Ya **no** declara dependencia directa de `:datos`: las entidades llegan por
`:repositorio`, que las expone con `api(project(":datos"))`. La configuración `api`
también permite que el `androidTest` de `:app` instancie los ViewModels con
`RepositorioProvider`.

### `:repositorio` (Kotlin puro)

`repositorio/src/main/java/com/duoc/pizzeriaapp/repositorio/`

- **Interfaces**:
  - `ClienteRepositorio`: `clientes: StateFlow<List<Cliente>>`,
    `registrar(cliente: Cliente): Cliente`, `actualizar(cliente: Cliente): Boolean`
    y `eliminar(cliente: Cliente): Boolean` (resuelve por `Cliente.id`).
  - `ProductoRepositorio`: `productos: StateFlow<List<Producto>>`.
  - `PedidoRepositorio`: `pedidos: StateFlow<List<Pedido>>`,
    `registrar(cliente, items, notas): Pedido?`, `marcarEnviado(pedido): Boolean`,
    `eliminar(pedido): Boolean` (cancelación lógica a `CANCELADO`; `false` si
    no es una transición válida) y `obtenerPorId(id): Pedido?` (lectura sobre la
    instantánea publicada, con implementación por defecto en la interfaz).
  - `EmpleadoRepositorio`: `autenticar(usuario, contrasena): Empleado?`,
    `obtenerPorUsuario(usuario): Empleado?` y
    `restablecerContrasena(usuario, nuevaContrasena): Boolean`.
- **Implementaciones**: `PizzeriaClienteRepositorio`, `PizzeriaProductoRepositorio`,
  `PizzeriaPedidoRepositorio` y `PizzeriaEmpleadoRepositorio`. Envuelven
  `DatosDemo.instancia` (`Pizzeria`) de `:datos` y son el único código fuera de
  `:datos` que conoce esa clase. Cada una permite inyectar una `Pizzeria`
  distinta para las pruebas.
- **Estado observable**: cada implementación mantiene un `MutableStateFlow`
  privado y publica un `StateFlow` inmutable. `registrar()`, `actualizar()`,
  `eliminar()`, `marcarEnviado()` y `eliminar(pedido)` actualizan el flujo
  cuando la operación tiene éxito. Como los `Pedido` del dominio se mutan en el
  lugar, el repositorio de pedidos publica una copia de cada pedido para que
  `StateFlow` detecte el cambio de estado; las operaciones resuelven la
  instancia canónica por `id`.
- **Punto de ensamblado**: `RepositorioProvider` expone las cuatro instancias
  tipadas por interfaz (`clientes`, `productos`, `pedidos`, `empleados`),
  compartiendo la misma fuente. Inyección manual, sin Hilt/Koin.

Solo se envolvieron las operaciones que los ViewModels usan realmente. El resto
de la API de `Pizzeria` (`verificarDisponibilidad`, `asignarRepartidor`,
`obtenerPedido`, `generarReporte`, etc.) permanece en `:datos` sin pasar por la
capa de repositorios.

### `:datos` (dominio y datos de demostración)

`datos/src/main/java/com/duoc/pizzeriaapp/`

- **`Cliente`**: conserva un `id` estable generado con `SecuenciaClientes` de
  `:utilidades` y `copiar(...)` para editar sin perder el identificador.
- **`Empleado`** (en `modelo/`): personal autorizado separado de
  `Cliente`/`Usuario`. Normaliza `usuario` y `respuestaSeguridad` (`trim` +
  `lowercase`); conserva solo `contrasenaHash` calculado con SHA-256
  (`Seguridad.kt` de `:utilidades`). Expone `verificarContrasena`,
  `verificarRespuesta` y `restablecerContrasena`.
- **`EstadoPedido` / `Pedido` / `Repartidor`**: se agrega el estado terminal
  `CANCELADO`. Las transiciones permiten cancelar desde `EN_PREPARACION`,
  `LISTO` y `EN_CAMINO`; `ENVIADO` y `CANCELADO` no permiten más cambios.
  `Pedido.puedeCancelarse()` delega en la máquina de estados y los `when`
  exhaustivos de `Pizzeria.asignarRepartidor`, `Repartidor.entregarPedido` y
  `Pedido.esTransicionPermitida` incluyen `CANCELADO`.
- **`Pizzeria`**: agrega `actualizarCliente`, `eliminarCliente` y
  `cancelarPedido` (cancelación lógica), además de las operaciones de empleados
  (`registrarEmpleado`, `listarEmpleados`, `obtenerEmpleadoPorUsuario`,
  `restablecerContrasenaEmpleado`). El resto de la API de dominio se mantiene,
  incluido `leerResumen()`.
- **`DatosDemo`**: mantiene los dos pedidos demo y siembra el empleado demo
  `admin` para login y recuperación (ver “Datos de demostración”).

### `:ui` (Compose + ViewModels)

`ui/src/main/java/com/duoc/pizzeriaapp/ui/`

- `viewmodel/`
  - `AutenticacionViewModel`: máquina de sub-estados `PasoAutenticacion`
    (`LOGIN`, `RECUPERACION_USUARIO`, `RECUPERACION_PREGUNTA`,
    `RECUPERACION_NUEVA_CONTRASENA`, `AUTENTICADO`). Valida entradas vacías,
    credenciales incorrectas, respuesta de seguridad normalizada y confirmación
    de nueva contraseña; depende solo de `EmpleadoRepositorio`.
  - `MainViewModel`: solo totales (`totalClientes`, `totalPedidos`,
    `nombreUltimoCliente`). Combina los flujos de `ClienteRepositorio` y
    `PedidoRepositorio` y publica los totales sin método de refresco manual.
  - `RegistroViewModel`: formularios de cliente y pedido/carrito (validación por
    campo, carrito, selección de cliente, mensajes, flag de registro). Observa
    el flujo de clientes para mantener la lista y la selección; la selección
    sigue usando `equals` (nombre + correo), no `id` (riesgo conocido abajo).
  - `ConsultaViewModel`: listado de productos observando `ProductoRepositorio`.
  - `ClientesViewModel`: lista completa, `clientesFiltrados` (filtro por
    nombre/zona y orden A-Z/Z-A calculados una vez por emisión con `combine`),
    edición con validación por campo, eliminación y mensajes de resultado.
  - `PedidosViewModel`: agrupa `pedidosActivos`, `pedidosEnviados` y
    `pedidosCancelados`; combina el filtro de estado `FiltroPedidos` con rango
    de fechas inclusivo (`desde`/`hasta`) y `OrdenPedidos` (fecha descendente o
    mayor total) mediante `combine`. Expone `puedeMarcarEnviado`,
    `puedeCancelar`, `marcarEnviado`, `cancelarPedido`, `cambiarFiltro`,
    `cambiarOrden`, `cambiarDesde`, `cambiarHasta` y `limpiarFiltroFechas`.
  - `NavegacionViewModel`: navegación y carga simulada, sin repositorio.
- `pantallas/` — Composables que reciben los ViewModels y renderizan su estado:
  - `PantallaAutenticacion`: login, recuperación de usuario, pregunta de
    seguridad y nueva contraseña; los campos de contraseña usan
    `PasswordVisualTransformation` y `remember` para no persistirse en el Bundle.
  - `PantallaClientes`: filtro por texto, orden A-Z/Z-A, formulario de edición
    y eliminación por tarjeta.
  - `PantallaPedidos`: filtros por estado y fechas (`DatePickerDialog` Material3),
    orden, acciones de seguimiento/compartir, marcar enviado y cancelar según
    los booleanos expuestos por el ViewModel; secciones Activos/Enviados/Cancelados.
- `AppPizzeria`: raíz Compose que alterna entre `PantallaAutenticacion` y
  `ResumenScreen` según `PasoAutenticacion`, con `Crossfade` de 300 ms.
  `ResumenScreen` recibe `onCerrarSesion` para el botón “Salir”.
- `navegacion/`, `componentes/`, `theme/` — se mantienen respecto a semanas
  anteriores.
- Todos los ViewModels con constructor se crean con `viewModel { ... }` y
  `RepositorioProvider` como dependencia por defecto de cada pantalla. Ningún
  ViewModel importa `Context` ni clases de Android framework.

## Autenticación y seguridad (Semana 9)

- **Login**: `PantallaAutenticacion` → `AutenticacionViewModel.iniciarSesion`
  → `EmpleadoRepositorio.autenticar` → `Empleado.verificarContrasena` (compara
  hashes SHA-256). Credenciales vacías o incorrectas muestran un mensaje claro
  sin cerrar la app.
- **Recuperación**: “Olvidé mi contraseña” → usuario → se muestra la pregunta
  de seguridad de ese empleado → respuesta normalizada (`trim` + `lowercase`)
  → nueva contraseña + confirmación → `restablecerContrasena` → vuelve al login
  con mensaje. Todo el flujo vive en `:ui` y es autocontenido: no hay envío
  real ni simulado de correo/SMS.
- **Credenciales demo** (documentadas aquí; la UI solo muestra “Demo: usuario
  admin (ver README)”, sin contraseña):
  - Usuario: `admin`
  - Contraseña inicial: `admin123`
  - Pregunta: “¿Cuál es el nombre de tu primera mascota?”
  - Respuesta: `Firulais` (se compara sin distinguir mayúsculas ni espacios)
- **Límite de seguridad asumido**: se usa SHA-256 de la stdlib de Java sin sal,
  acorde a KISS del proyecto académico. No es cifrado de nivel productivo; no
  se agregaron librerías de autenticación externas (Firebase Auth, etc.).

## CRUD, filtros y cancelación (Semana 9)

- **Cliente**: crear (registro), leer (flujo), actualizar (por `id` estable,
  conservando el identificador) y eliminar (por `id`). `ClientesViewModel`
  valida los mismos campos que el registro y expone errores por campo.
- **Pedido**: crear y leer ya existían; actualizar se mantiene vía cambios de
  estado válidos (`marcarEnviado`) y eliminar se implementa como cancelación
  lógica (`CANCELADO`), por lo que el pedido permanece en el historial y se
  muestra en la sección “Cancelados”. No se puede cancelar un pedido ya
  `ENVIADO` o `CANCELADO`.
- **Filtros y orden en ViewModels**:
  - Clientes: `ClientesViewModel` combina lista + filtro + orden en un
    `combine` y publica `clientesFiltrados`; el composable solo lo observa.
  - Pedidos: `PedidosViewModel` combina lista + estado + orden + `desde` +
    `hasta` en un `combine`; el rango de fechas es inclusivo y
    `limpiarFiltroFechas()` restablece ambos extremos.
- **Organización visual**: `PantallaPedidos` separa Activos, Enviados y
  Cancelados; `PantallaClientes` permite ordenar A-Z/Z-A y filtrar por nombre o
  zona.
- **Mejora pendiente (no bloqueante)**: eliminar cliente y cancelar pedido se
  ejecutan con un toque, sin diálogo de confirmación.

## Componentes de Android (Semana 8)

Todo el código dependiente del framework vive en `:app`
(`app/src/main/java/com/duoc/pizzeriaapp/`); `:ui` solo expone pantallas
Compose y ViewModels sin `Context` ni `NotificationManager`.

Estructura de `:app` por responsabilidad:

```text
app/src/main/java/com/duoc/pizzeriaapp/
├── PizzeriaApp.kt              # Application: coordinador de notificaciones
├── activities/                 # MainActivity y SeguimientoRepartidorActivity
├── connectivity/               # ConectividadMonitor (NetworkCallback)
├── intents/                    # IntentsPedido (explícito, implícito y deep link)
├── notifications/              # coordinador, notificador, transiciones y Worker
├── providers/                  # PedidoContentProvider
└── services/                   # NotificacionPedidoService
```

### Activity: `SeguimientoRepartidorActivity`

- Segunda Activity real, `exported="false"`, `ComponentActivity` + `setContent`
  con Material3.
- Recibe `EXTRA_PEDIDO_ID: Int` por **Intent explícito** desde `MainActivity`
  (o desde el deep link). La pantalla está en `:ui`
  (`PantallaSeguimientoRepartidor`) y usa `SeguimientoViewModel`, que publica
  `LiveData<Pedido?>` con `PedidoRepositorio.obtenerPorId(id)`.
- Muestra pedido, cliente, estado y, si existe, nombre/zona/distancia del
  repartidor. Si `repartidor == null` informa “sin asignar”, la zona de entrega
  y que la distancia se conoce al despachar: nunca usa `!!`.
- La navegación interna de Resumen/Clientes/Productos/Pedidos sigue intacta.

### Service y notificaciones: `NotificacionPedidoService`

- `PizzeriaApp` (`Application`) crea un `NotificacionPedidoCoordinador` con
  alcance de proceso que observa `RepositorioProvider.pedidos.pedidos`, por lo
  que ya no depende de que `MainActivity` esté visible. La primera emisión
  siembra el estado previo y no notifica; las transiciones a `EN_CAMINO` o
  `ENVIADO` disparan el aviso. Los ViewModels siguen sin conocer `Context`.
- En **primer plano**, el coordinador arranca `NotificacionPedidoService`
  (`Service` corto), que publica la notificación mediante `NotificadorPedido` y
  llama `stopSelf(startId)`; `START_NOT_STICKY`.
- En **segundo plano**, o si el Service no puede iniciar por restricciones de
  Android 8+/12+, encola `NotificacionPedidoWorker` con WorkManager. WorkManager
  persiste la solicitud de trabajo y publica la notificación sin depender del
  ciclo de vida de la Activity.
- `NotificadorPedido` centraliza el canal `seguimiento_pedidos` (API 26+), el
  `PendingIntent` explícito (`FLAG_IMMUTABLE`) hacia
  `SeguimientoRepartidorActivity` y la comprobación de `POST_NOTIFICATIONS`.
- `POST_NOTIFICATIONS` se solicita en runtime (API 33+) cuando el coordinador
  deja un aviso pendiente; `MainActivity` recoge ese estado y, al concederlo,
  el coordinador continúa con la publicación. En API < 33 no aplica.

### Content Provider: `PedidoContentProvider`

- Authority `com.duoc.pizzeriaapp.provider`, solo lectura:
  - `content://com.duoc.pizzeriaapp.provider/pedidos`
  - `content://com.duoc.pizzeriaapp.provider/pedidos/{id}`
- Devuelve un `MatrixCursor` con `_ID`, `cliente`, `estado`, `repartidor`,
  `zona`, `distancia_km`, `fecha`, `total` y `notas`, leyendo la instantánea de
  `RepositorioProvider.pedidos.pedidos.value` (sin base de datos nueva y sin
  instanciar otro repositorio).
- `insert`/`update`/`delete` lanzan `UnsupportedOperationException`.
- `query` valida el contrato: rechaza columnas fuera de `COLUMNAS` y parámetros
  no soportados (`selection`, `selectionArgs`, `sortOrder`) con
  `IllegalArgumentException`.
- Manifest: `exported="true"` + `readPermission` apuntando al permiso propio
  `com.duoc.pizzeriaapp.permission.LEER_PEDIDOS` (`protectionLevel="normal"`).
  No se declara `writePermission`.
- `PedidoContentProviderTest` (instrumentada) consulta el provider desde el
  mismo uid de la app, verifica columnas/parámetros inválidos y que las
  operaciones de escritura sean rechazadas. **Nota:** `adb shell content query`
  corre como usuario `shell`, que no posee el permiso `normal`, por lo que esa
  vía externa será rechazada; la evidencia se obtiene con el test o desde la
  propia app.

### Conectividad: `ConectividadMonitor` (`NetworkCallback`)

- Reemplaza al `BroadcastReceiver` de conectividad: registra un
  `ConnectivityManager.NetworkCallback` por defecto en `MainActivity.onStart`
  y lo libera en `onStop`.
- Detecta el transporte `TRANSPORT_WIFI` con `NET_CAPABILITY_INTERNET` y avisa
  solo en la transición de “sin Wi-Fi” a “Wi-Fi con Internet”, mostrando el
  `Toast` de “sincronización simulada”. Se apoya en `ACCESS_NETWORK_STATE`.

### Intents (Paso 3)

1. **Explícito:** botón “Seguimiento” en cada pedido →
   `Intent(MainActivity, SeguimientoRepartidorActivity)` con
   `EXTRA_PEDIDO_ID`. Lo construye `IntentsPedido.seguimiento(...)`.
2. **Implícito:** botón “Compartir” en Pedidos y en la pantalla de seguimiento →
   `ACTION_SEND` + `type="text/plain"` + `Intent.createChooser`.
3. **Deep link:** `MainActivity` tiene `launchMode="singleTop"` y un filtro
   `VIEW` + `DEFAULT` + `BROWSABLE` para `pizzeriaapp://confirmacion/{idPedido}`.
   Se procesa en `onCreate` y `onNewIntent`; si el pedido existe abre el
   seguimiento, si no muestra un aviso. El deep link se atiende directamente
   en `MainActivity`, por lo que no pasa por el gate de autenticación de
   `AppPizzeria` (decisión de alcance académico documentada). Prueba:

   ```
   adb shell am start -a android.intent.action.VIEW -d "pizzeriaapp://confirmacion/1001"
   ```

### Datos de demostración

`DatosDemo` mantiene los dos pedidos demo. El segundo se avanza con la API
existente (`cambiarEstado(LISTO)` + `Pizzeria.asignarRepartidor`), de modo que
queda **EN_CAMINO con repartidor asignado** para probar la pantalla de
seguimiento y el aviso `EN_CAMINO → ENVIADO`. La máquina de estados conserva
esas transiciones y suma `CANCELADO` como estado terminal.

También siembra el empleado demo para login y recuperación:
usuario `admin`, contraseña `admin123`, pregunta “¿Cuál es el nombre de tu
primera mascota?” y respuesta `Firulais` (ver “Autenticación y seguridad”).

## Flujo reactivo

```
Pizzeria / DatosDemo (:datos)
    └── Repositorio (:repositorio)  MutableStateFlow → StateFlow
            └── ViewModel (:ui)      collect en viewModelScope → LiveData
                    └── View (:ui)   observeAsState
```

- Las altas, ediciones y bajas de clientes se reflejan en `MainViewModel`,
  `ClientesViewModel` y `RegistroViewModel` sin que ninguna pantalla llame a
  `actualizar()`.
- Un pedido nuevo, un cambio de estado o una cancelación actualizan
  automáticamente `MainViewModel` y `PedidosViewModel`.
- `PantallaPedidos` y `PantallaClientes` no repiten reglas de negocio: consumen
  `PedidosViewModel.puedeMarcarEnviado()`, `puedeCancelar()` y los booleanos o
  listas publicados por los ViewModels.
- Los filtros y órdenes se recalculan una sola vez por emisión en
  `ClientesViewModel` y `PedidosViewModel` mediante `combine` + `StateFlow`; las
  listas resultantes se publican como `LiveData` para la View.
- Autenticación: `PantallaAutenticacion` → `AutenticacionViewModel` →
  `EmpleadoRepositorio` → `Pizzeria`; los cambios de paso se animan en `:ui`,
  sin lógica de negocio en los composables.

## Principios aplicados

- **SRP** — cada clase de `:repositorio` y cada ViewModel tiene una única razón
  de cambio (acceso a un tipo de dato, o presentación de una pantalla).
- **Inversión de dependencias (parte de SOLID)** — los ViewModels dependen de
  interfaces (`ClienteRepositorio`, `PedidoRepositorio`, `EmpleadoRepositorio`,
  etc.), nunca de `Pizzeria`, `DatosDemo` ni de las implementaciones concretas.
  `Empleado` y su repositorio siguen exactamente este patrón.
- **KISS** — sin librerías de inyección de dependencias, sin Navigation Compose
  ni librerías de autenticación externas; la seguridad de contraseña usa
  SHA-256 de la stdlib de Java con alcance académico. Las Views permanecen
  composables simples sin lógica propia.

## Evidencias

### Semana 9 — `Capturas_Semana9/`

Capturadas en emulador Pixel 4 con API 37 (Android 16/17 preview) sobre el
build debug actual, con los datos demo reiniciados (`pm clear`):

| Archivo | Contenido |
|---|---|
| `1. Login de empleado.png` | Pantalla de acceso con login de empleado (usuario/contraseña) y aviso de demo sin exponer la clave |
| `2. Login fallido con credenciales invalidas.png` | Error “Usuario o contraseña incorrectos.” tras `admin` / `admin124` |
| `3. Recuperacion pregunta de seguridad.png` | Recuperación: usuario `admin` y pregunta de seguridad del empleado |
| `4. Recuperacion nueva contrasena.png` | Respuesta correcta y formulario de nueva contraseña con confirmación |
| `5. Contrasena actualizada.png` | Mensaje “Contraseña actualizada. Inicia sesión.” de vuelta en el login |
| `6. Resumen con logo totales y accesos.png` | Resumen: logo, totales de clientes/pedidos, accesos directos y formularios |
| `7. Cliente registrado.png` | Alta de `Eva Luna` reflejada en “Clientes registrados: 5” y mensaje de registro |
| `8. Clientes con filtro y orden.png` | `PantallaClientes`: búsqueda por `eva`, orden A-Z/Z-A y tarjeta con Editar/Eliminar |
| `9. Editar cliente.png` | Formulario “Editar cliente” precargado con Guardar cambios/Cancelar |
| `10. Cliente actualizado.png` | Edición confirmada: “Cliente actualizado: Eva Maria”, zona Sur en la tarjeta |
| `11. Cliente eliminado.png` | Eliminación confirmada: “Cliente eliminado: Eva Maria” y lista filtrada vacía |
| `12. Menu de navegacion.png` | Menú superior con Resumen, Clientes, Productos y Pedidos |
| `13. Pedido registrado.png` | Registro de `#1003` para Ana Pérez y “Pedidos realizados: 3” |
| `14. Pedidos con filtros y activos.png` | `PantallaPedidos`: filtros Estado/Fechas/Ordenar y sección Activos con #1001 y #1002 |
| `15. Pedidos filtro por rango de fechas.png` | Diálogo Material3 de selección de fecha para el filtro “Desde” |
| `16. Seguimiento con repartidor asignado.png` | Seguimiento de `#1002`: En camino, Valentina Díaz, Norte, 3.0 km |
| `17. Permiso POST_NOTIFICATIONS en runtime.png` | Diálogo del sistema al marcar `#1001` como enviado (API 33+) |
| `18. Pedido marcado como enviado.png` | “Pedido #1001 marcado como enviado.” y reordenamiento de secciones |
| `19. Notificacion de pedido enviado.png` | Panel de notificaciones con “Pedido #1001: Enviado” |
| `20. Notificacion abre el seguimiento.png` | `PendingIntent` abre el seguimiento de `#1001` en estado Enviado |
| `21. Pedido cancelado.png` | Cancelación lógica de `#1002`: “Pedido #1002 cancelado.” |
| `22. Pedidos enviados y cancelados.png` | Secciones Enviados (#1001) y Cancelados (#1002, Estado: Cancelado) |
| `23. Pedidos filtrados por cancelados.png` | Filtro de estado “Cancelados” mostrando solo `#1002` |
| `24. Error login campos vacios.png` | Validación de login: “Ingresa usuario y contraseña.” |
| `25. Errores validacion formulario cliente.png` | Errores por campo: nombre obligatorio, teléfono, correo y zona inválidos |
| `26. Catalogo de productos.png` | `PantallaProductos`: catálogo de pizzas, combo y bebida con categoría y precio |

Los totales vigentes de la suite unitaria (Semana 9, `.\gradlew.bat test`):

| Módulo | Tests |
|---|---|
| `:utilidades` | 16 |
| `:datos` | 27 |
| `:repositorio` | 11 |
| `:ui` | 46 |
| `:app` | 10 |
| **Total** | **110 / 110, 0 fallos** |

## Pruebas

```
./gradlew test                        # unitarias JVM (:utilidades, :datos, :repositorio, :ui, :app)
./gradlew :app:compileDebugAndroidTestKotlin
./gradlew connectedDebugAndroidTest   # instrumentadas (:app, requiere emulador)
```

- `:repositorio`: `RepositoriosTest` cubre el estado publicado de clientes
  (registrar, actualizar y eliminar), catálogo, registro de pedidos, transición
  a enviado, lectura por id, eliminación lógica a `CANCELADO`, autenticación y
  restablecimiento de contraseña de empleados y el provider compartido.
- `:ui`: `AutenticacionViewModelTest`, `MainViewModelTest`,
  `RegistroViewModelTest`, `ConsultaViewModelTest`, `ClientesViewModelTest`,
  `PedidosViewModelTest` y `SeguimientoViewModelTest` usan fakes en memoria
  (`RepositoriosFake`) que publican `StateFlow`, junto con `MainDispatcherRule`
  e `InstantTaskExecutorRule`. Se cubren login/recuperación, CRUD y
  filtro/orden de clientes, cancelación de pedidos, filtro por estado + rango
  de fechas inclusivo, orden por fecha/total, reacción a nuevas emisiones sin
  métodos de refresco, seguimiento por id y validación en vivo.
- `:app`: pruebas unitarias JVM (`IntentsPedidoTest` para el parseo del deep
  link y `NotificacionTransicionesTest` para la regla de notificación, que solo
  dispara en `EN_CAMINO`/`ENVIADO`) y pruebas instrumentadas de navegación y
  progreso. `NavegacionInstrumentedTest` ahora inicia sesión con el empleado
  demo (`admin` / `admin123`) antes de navegar. `PedidoContentProviderTest`
  cubre la lectura del provider por URI y por id, rechaza columnas/parámetros
  inválidos y verifica que `insert`, `update` y `delete` rechacen la escritura.
- `:datos` y `:utilidades`: pruebas de dominio (empleado y SHA-256,
  cancelación y combinación de pedidos, CRUD de clientes) y de las utilidades
  de validación/formato/seguridad.
- Los tests instrumentados requieren emulador o dispositivo; los unitarios se
  ejecutan con `./gradlew test`.

## Notas y limitaciones conocidas

- `DatosDemo` sigue siendo la fuente única de datos en memoria; fuera de
  `:datos` solo se accede a través de `:repositorio`. Siembra dos pedidos demo
  y el empleado demo para login/recuperación.
- **SHA-256 sin sal**: medida de seguridad académica con la stdlib de Java, no
  apta para producción. No se agregaron librerías externas. La contraseña no se
  muestra en la UI ni en logs/Toasts; la credencial demo está documentada solo
  en este README.
- **Deep link**: `pizzeriaapp://confirmacion/{id}` sigue abriendo
  `SeguimientoRepartidorActivity` directamente desde `MainActivity` sin pasar
  por el login; decisión de alcance académico documentada.
- **Selección de cliente en `RegistroViewModel`**: se compara por `equals`
  (nombre + correo), no por `id`; si se edita o elimina el cliente seleccionado
  puede perderse la selección y re-seleccionarse el último cliente de la lista.
  Es un riesgo conocido y aceptado para esta pasada.
- **Cancelación lógica de pedidos**: `CANCELADO` conserva el pedido en el
  historial y el Content Provider lo sigue mostrando con estado `"Cancelado"`.
  Eliminar cliente y cancelar pedido se ejecutan sin diálogo de confirmación
  (mejora de UX pendiente).
- Sin envío real ni simulado de correo/SMS: la recuperación es la pregunta de
  seguridad, autocontenida.
- Permisos: `POST_NOTIFICATIONS` (runtime en API 33+),
  `ACCESS_NETWORK_STATE` (`NetworkCallback` de conectividad) y el permiso propio
  `com.duoc.pizzeriaapp.permission.LEER_PEDIDOS` que protege el Content Provider.
- Dependencias de `:app`: `androidx.work:work-runtime-ktx` y
  `androidx.lifecycle:lifecycle-process` (sin cambios respecto a la semana 8).
- Se requiere API 26+ en ejecución por `java.time.LocalDate` (`:app` aplica
  desugaring para API 24/25), sin cambios respecto a semanas anteriores.
- Las capturas de `Capturas_Semana9/` corresponden al build actual y a los
  datos demo reiniciados.
