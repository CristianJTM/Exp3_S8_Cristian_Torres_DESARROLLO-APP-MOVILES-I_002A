# PizzeriaApp

Aplicación Android (Kotlin + Jetpack Compose) de la **Semana 8**: integración de
componentes fundamentales de Android (Activity, Service, Content Provider,
conectividad vía `NetworkCallback` y notificaciones con WorkManager) e Intents
sobre la arquitectura **MVVM** con repositorios reactivos de la semana 7.

## Estado

Semana 8: se agrega funcionalidad nueva sin desarmar la arquitectura previa.
Se conservan la navegación interna de la semana 6 (NavegacionViewModel +
AnimatedVisibility) y la capa de repositorios de la semana 7; se suman una
segunda Activity real, un Service de notificación, un Content Provider de solo
lectura, conectividad en tiempo real y los tres tipos de Intent (explícito,
implícito y deep link).

Como evolución posterior a la entrega, los repositorios exponen su estado con
`StateFlow` y los ViewModels lo observan: se eliminaron los refrescos manuales
(`actualizar()`) y el callback `alCambiarDatos`.

Tras la retroalimentación de la semana 8 se aplicaron mejoras de robustez:
el Content Provider valida columnas y parámetros de consulta, la detección de
conectividad migró de `BroadcastReceiver` a `ConnectivityManager.NetworkCallback`,
las notificaciones se coordinan a nivel de aplicación (Service en primer plano
y WorkManager en segundo plano) y los componentes nativos de `:app` se
reorganizaron en paquetes por responsabilidad.

## Patrón MVVM aplicado

| Componente | Dónde vive | Qué contiene |
|---|---|---|
| **Model** | `:datos` + `:repositorio` | Entidades de dominio, lógica de negocio (`:datos`) y la abstracción de acceso a datos vía interfaces (`:repositorio`) |
| **ViewModel** | `:ui/viewmodel/` | `MainViewModel`, `RegistroViewModel`, `ConsultaViewModel`, `ClientesViewModel`, `PedidosViewModel`, `SeguimientoViewModel`, `NavegacionViewModel` |
| **View** | `:ui/pantallas/` y `:ui/componentes/` | Composables de Jetpack Compose, sin lógica de negocio |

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
              └──────────────→ :utilidades   (formateo y validaciones)
```

`:ui` declara `api(project(":repositorio"))` y `implementation(project(":utilidades"))`.
Ya **no** declara dependencia directa de `:datos`: las entidades llegan por
`:repositorio`, que las expone con `api(project(":datos"))`. La configuración `api`
también permite que el `androidTest` de `:app` instancie los ViewModels con
`RepositorioProvider`.

### `:repositorio` (Kotlin puro, nuevo esta semana)

`repositorio/src/main/java/com/duoc/pizzeriaapp/repositorio/`

- **Interfaces**:
  - `ClienteRepositorio`: `clientes: StateFlow<List<Cliente>>` y
    `registrar(cliente: Cliente): Cliente` (la API real de `Pizzeria` nunca
    devuelve null al registrar).
  - `ProductoRepositorio`: `productos: StateFlow<List<Producto>>`.
  - `PedidoRepositorio`: `pedidos: StateFlow<List<Pedido>>`,
    `registrar(cliente, items, notas): Pedido?`, `marcarEnviado(pedido): Boolean`
    y `obtenerPorId(id): Pedido?` (lectura sobre la instantánea publicada,
    con implementación por defecto en la interfaz).
- **Implementaciones**: `PizzeriaClienteRepositorio`, `PizzeriaProductoRepositorio`
  y `PizzeriaPedidoRepositorio`. Envuelven `DatosDemo.instancia` (`Pizzeria`) de
  `:datos` y son el único código fuera de `:datos` que conoce esa clase. Cada una
  permite inyectar una `Pizzeria` distinta para las pruebas.
- **Estado observable**: cada implementación mantiene un `MutableStateFlow`
  privado y publica un `StateFlow` inmutable. `registrar()` y `marcarEnviado()`
  actualizan el flujo cuando la operación tiene éxito. Como los `Pedido` del
  dominio se mutan en el lugar, el repositorio de pedidos publica una copia
  inmutable de cada pedido para que `StateFlow` detecte el cambio de estado; al
  marcar enviado se resuelve la instancia canónica por `id`.
- **Punto de ensamblado**: `RepositorioProvider` expone las tres instancias
  tipadas por interfaz (`clientes`, `productos`, `pedidos`), compartiendo la misma
  fuente. Inyección manual, sin Hilt/Koin.

Solo se envolvieron las operaciones que los ViewModels usan realmente. El resto
de la API de `Pizzeria` (`verificarDisponibilidad`, `asignarRepartidor`,
`obtenerPedido`, `generarReporte`, etc.) permanece en `:datos` sin pasar por la
capa de repositorios.

### `:datos` (sin cambios de API pública)

Mismo contenido que la semana 6: `modelo/`, `servicio/` (incluido `DatosDemo`),
`DatosUtil.kt`. No se modifica su API. `leerResumen()` sigue existiendo, aunque
`:ui` ya no lo usa: `MainViewModel` calcula los totales desde los repositorios.

### `:ui` (reestructurado)

`ui/src/main/java/com/duoc/pizzeriaapp/ui/`

- `viewmodel/`
  - `MainViewModel`: solo totales (`totalClientes`, `totalPedidos`,
    `nombreUltimoCliente`). Combina los flujos de `ClienteRepositorio` y
    `PedidoRepositorio` y publica los totales sin método de refresco manual.
  - `RegistroViewModel`: formularios de cliente y pedido/carrito (validación por
    campo, carrito, selección de cliente, mensajes, flag de registro). Depende de
    `ClienteRepositorio`, `ProductoRepositorio` y `PedidoRepositorio`. Observa el
    flujo de clientes para mantener la lista y la selección válida; no usa
    callbacks ni refrescos manuales. Expone además `zonas`.
  - `ConsultaViewModel`: listado de productos observando `ProductoRepositorio`.
  - `ClientesViewModel`: listado de clientes observando `ClienteRepositorio`.
  - `PedidosViewModel`: pedidos agrupados en `pedidosActivos` y
    `pedidosEnviados` a partir del flujo de `PedidoRepositorio`; expone
    `marcarEnviado()` y `puedeMarcarEnviado()`.
  - `NavegacionViewModel`: navegación y carga simulada, sin repositorio.
- `pantallas/` — Composables que reciben los ViewModels y renderizan su estado.
  La lógica de dominio quedó fuera: el rango de cantidades se aplica en
  `RegistroViewModel.actualizarCantidad`, el agrupamiento de pedidos en
  `PedidosViewModel` y las zonas en `RegistroViewModel`.
- `navegacion/`, `componentes/`, `theme/` — sin cambios de rol respecto a la
  semana 6.
- Todos los ViewModels con constructor se crean con `viewModel { ... }` y
  `RepositorioProvider` como parámetro por defecto de cada pantalla.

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
   seguimiento, si no muestra un aviso. Prueba:

   ```
   adb shell am start -a android.intent.action.VIEW -d "pizzeriaapp://confirmacion/1001"
   ```

### Datos de demostración

`DatosDemo` mantiene los dos pedidos demo. El segundo se avanza con la API
existente (`cambiarEstado(LISTO)` + `Pizzeria.asignarRepartidor`), de modo que
queda **EN_CAMINO con repartidor asignado** para probar la pantalla de
seguimiento y el aviso `EN_CAMINO → ENVIADO`; la máquina de estados no se
modificó.

## Flujo reactivo

```
Pizzeria / DatosDemo (:datos)
    └── Repositorio (:repositorio)  MutableStateFlow → StateFlow
            └── ViewModel (:ui)      collect en viewModelScope → LiveData
                    └── View (:ui)   observeAsState
```

- Las altas de clientes se reflejan en `MainViewModel`, `ClientesViewModel` y
  `RegistroViewModel` sin que ninguna pantalla llame a `actualizar()`.
- Un pedido nuevo o un cambio de estado actualiza automáticamente
  `MainViewModel` y `PedidosViewModel`.
- `PantallaPedidos` ya no repite la regla de negocio: consume
  `PedidosViewModel.puedeMarcarEnviado()`.

## Principios aplicados

- **SRP** — cada clase de `:repositorio` y cada ViewModel tiene una única razón
  de cambio (acceso a un tipo de dato, o presentación de una pantalla).
- **Inversión de dependencias (parte de SOLID)** — los ViewModels dependen de
  interfaces (`ClienteRepositorio`, etc.), nunca de `Pizzeria`, `DatosDemo` ni de
  las implementaciones concretas.
- **KISS** — sin librerías de inyección de dependencias, sin Navigation Compose;
  las Views permanecen composables simples sin lógica propia.

## Evidencias

`Capturas_Semana8/`:

| Archivo | Contenido |
|---|---|
| `1. Estructura modular y componentes de la semana 8.png` | Project view: los 5 módulos y los 6 componentes nuevos de `:app` |
| `2. Pantalla Resumen con logo y saludo.png` | MainActivity: logotipo vectorial, saludo exacto, totales y formularios |
| `3. Pedidos con acciones Seguimiento y Compartir.png` | Listado con #1001 y #1002 y los botones de Intent |
| `4. Seguimiento con repartidor asignado.png` | SeguimientoRepartidorActivity: #1002, Valentina Díaz, Norte, 3.0 km, En camino |
| `5. Seguimiento sin repartidor asignado.png` | #1001 sin repartidor: texto claro con zona de entrega, sin `!!` |
| `6. Compartir pedido con Intent implicito.png` | `ACTION_SEND` + chooser del sistema |
| `7. Deep link de confirmacion.png` | `pizzeriaapp://confirmacion/1001` con Toast y seguimiento abierto |
| `8. Permiso POST_NOTIFICATIONS en runtime.png` | Diálogo del sistema al marcar enviado (API 33+) |
| `9. Notificacion de pedido enviado.png` | Notificación “Pedido #1002: Enviado” en el panel del sistema |
| `10. Notificacion abre el seguimiento.png` | `PendingIntent` abre el seguimiento de #1002 en Enviado |
| `11. Broadcast receiver Wi-Fi en accion.png` | Toast “Wi-Fi conectado: pedidos sincronizados (simulado)” (captura original; hoy lo dispara `ConectividadMonitor` con `NetworkCallback`) |
| `12. Content Provider y pruebas instrumentadas en verde.png` | `:app:connectedDebugAndroidTest` sobre `Pixel_4(AVD)` con `BUILD SUCCESSFUL` |
| `13. Tests unitarios.png` | `test --rerun-tasks`: tareas `test` de los 5 módulos y `BUILD SUCCESSFUL` |
| `14. Manifest con permisos.png` | `POST_NOTIFICATIONS`, `ACCESS_NETWORK_STATE` y permiso propio `LEER_PEDIDOS` |
| `15. Deep link.png` | `MainActivity` con `launchMode="singleTop"` e intent-filter VIEW/DEFAULT/BROWSABLE para `pizzeriaapp://confirmacion/{id}` |
| `16. Manifest con activity, service y provider.png` | `SeguimientoRepartidorActivity exported="false"`, `<service>` y `<provider exported="true" readPermission=...>` |

Capturadas en emulador Pixel 4 con API 37 (Android 16/17 preview), incluida la
ejecución de `connectedDebugAndroidTest` en verde. Los totales de la suite
unitaria (`.\gradlew.bat test --rerun-tasks`):

| Módulo | Tests |
|---|---|
| `:utilidades` | 14 |
| `:datos` | 16 |
| `:repositorio` | 8 |
| `:ui` | 27 |
| `:app` | 10 |
| **Total** | **75 / 75, 0 fallos** |

## Pruebas

```
./gradlew test                        # unitarias JVM (:utilidades, :datos, :repositorio, :ui, :app)
./gradlew :app:compileDebugAndroidTestKotlin
./gradlew connectedDebugAndroidTest   # instrumentadas (:app, requiere emulador)
```

- `:repositorio`: `RepositoriosTest` cubre el estado publicado de clientes,
  catálogo, registro de pedidos, transición a enviado, lectura por id y el
  provider compartido.
- `:ui`: `MainViewModelTest`, `RegistroViewModelTest`, `ConsultaViewModelTest`,
  `ClientesViewModelTest`, `PedidosViewModelTest` y `SeguimientoViewModelTest`
  usan fakes en memoria (`RepositoriosFake`) que publican `StateFlow`, junto con
  `MainDispatcherRule` e `InstantTaskExecutorRule`. Se verifica que los
  ViewModels reaccionan a nuevas emisiones sin llamar a métodos de refresco,
  que el seguimiento se actualiza por id y que la validación en vivo de
  `RegistroViewModel` publica y limpia errores por campo.
- `:app` suma pruebas unitarias JVM (`IntentsPedidoTest` para el parseo del deep
  link y `NotificacionTransicionesTest` para la regla de notificación) y
  conserva sus pruebas instrumentadas de navegación y progreso.
  `PedidoContentProviderTest` cubre la lectura del provider por URI y por id,
  rechaza columnas/parámetros inválidos y verifica que `insert`, `update` y
  `delete` rechacen la escritura; los ViewModels del test de progreso se
  construyen con `RepositorioProvider`.

## Notas

- `DatosDemo` sigue siendo la fuente única de datos de demostración, ahora
  accedida solo a través de `:repositorio` (fuera de `:datos`). El segundo pedido
  demo queda `EN_CAMINO` con repartidor usando la API de dominio existente.
- Permisos nuevos: `POST_NOTIFICATIONS` (runtime en API 33+) y
  `ACCESS_NETWORK_STATE` (`NetworkCallback` de conectividad). El permiso propio
  `com.duoc.pizzeriaapp.permission.LEER_PEDIDOS` protege el Content Provider.
- Dependencias nuevas en `:app`: `androidx.work:work-runtime-ktx` (avisos en
  segundo plano) y `androidx.lifecycle:lifecycle-process` (estado de primer
  plano). WorkManager persiste las solicitudes de aviso; los pedidos de
  demostración siguen en memoria en `:datos` como en el alcance original.
- Se requiere API 26+ en ejecución por `java.time.LocalDate` (`:app` aplica
  desugaring para API 24/25) — sin cambios respecto a semanas anteriores.
- Las capturas 1, 11 y 16 de `Capturas_Semana8/` corresponden a la entrega
  original; tras reorganizar paquetes y migrar a `NetworkCallback` conviene
  retomarlas para la evidencia final.
