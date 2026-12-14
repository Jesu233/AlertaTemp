# AlertaTemp – Alerta temprana por altas temperaturas

**Asignatura:** DSY1105 Desarrollo de Aplicaciones Móviles · **Evaluación Parcial 4**

App Android (Kotlin + Jetpack Compose, MVVM) para una empresa avícola de pollos de engorda.
Operarios, supervisores y jefaturas consultan desde el celular la temperatura y humedad de cada galpón,
reciben notificaciones críticas, revisan el historial, registran acciones correctivas y consultan el clima exterior.
Los datos se guardan en dos microservicios propios desarrollados en Spring Boot.

---

## 1. Nombre del proyecto

**AlertaTemp** (`com.example.appalertagalpones`)

| Repositorio | Contenido |
|---|---|
| `AlertaTemp` (este) | App móvil Android |
| `ms-usuarios` | Microservicio de usuarios y autenticación (Spring Boot + MySQL) |
| `ms-monitoreo` | Microservicio de galpones, mediciones, alertas y acciones (Spring Boot + MySQL) |

> Enlaces:
> - App: https://github.com/Jesu233/AlertaTemp
> - ms-usuarios: https://github.com/Yuler-Campos/ms-usuarios
> - ms-monitoreo: https://github.com/Jesu233/ms-monitoreo

---

## 2. Integrantes

| Integrante | Responsabilidades principales |
|---|---|
| Yuler Campos | Creación de **ms-usuarios** (login, CRUD y roles) y su conexión con la app (sesión y contactos). API externa Open-Meteo (clima exterior). Firma del APK (.jks) y README. |
| María Jesús Silva | Creación de **ms-monitoreo** (galpones, mediciones, alertas y acciones) y adaptación de la app para usarlo con Retrofit (CRUD de galpones, sincronización y caché en Room). Pruebas unitarias con JUnit y MockK. |

**Planificación (Trello):** [tablero Proyecto Android](https://trello.com/b/6ZroI8kh/proyecto-android) · Evidencia: `docs/capturas/trello.png`

---

## 3. Funcionalidades

### Sesión y roles
- Inicio de sesión contra **ms-usuarios** (`POST /api/usuarios/login`), con validación de formulario y opción "Mantener sesión iniciada" (DataStore).
- Cuatro roles con permisos distintos:
  - **Operario:** ve solo sus galpones, registra acciones y recibe notificaciones críticas.
  - **Supervisor:** ve los galpones a su cargo, el Panel general y recibe notificaciones críticas.
  - **Jefatura:** ve todo y **administra los galpones** (crear, editar y eliminar).
  - **Administrador:** **registra y administra las cuentas** de los trabajadores (crear, editar, cambiar rol, restablecer contraseña y eliminar) y consulta los galpones sin modificarlos.

### Cuentas de usuario
- **Registro de usuarios:** como es un sistema interno de la empresa, nadie crea su propia cuenta. El **administrador** registra a cada trabajador desde la pantalla **Usuarios** (usuario, nombre, rol, teléfono, correo y contraseña inicial).
- **Recuperación de contraseña:** en el login, "¿Olvidaste tu contraseña?" pide el usuario y el correo registrado. ms-usuarios genera un **código de 6 dígitos** que vence en **10 minutos**, sirve una sola vez y acepta máximo 5 intentos. El código llega como **notificación** (simula el SMS; si no hay permiso de notificaciones se muestra en pantalla) y con él se define la contraseña nueva.
- **Modificación de perfil:** cada usuario edita su nombre, teléfono y correo desde **Perfil**, y cambia su contraseña indicando la actual. El rol y el nombre de usuario solo los cambia el administrador.
- Todos los formularios validan cada campo con íconos y mensajes (formato de correo y teléfono, contraseña segura y confirmación).

### Monitoreo de galpones
- Lista de galpones con su temperatura, humedad y estado (Normal / Advertencia / Crítico), filtros por estado y diseño adaptable (1 o 2 columnas).
- Sincronización automática cada minuto con **ms-monitoreo**: cada lectura se guarda como medición y, si el galpón pasa a advertencia o crítico, se crea una alerta.
- Caché local con **Room**: si el servidor no responde, la app muestra los últimos datos guardados y un aviso "Sin conexión".
- Detalle del galpón con gráficos de temperatura y humedad (30 min, 2 h o todo), responsables (desde ms-usuarios), botón para llamar al supervisor e historial de mediciones.

### CRUD completo desde la interfaz
| Operación | Galpones (Jefatura) | Alertas | Acciones |
|---|---|---|---|
| Crear | Formulario "Agregar galpón" | Automática al cambiar el estado | Formulario "Registrar acción" (con foto opcional) |
| Leer | Lista y detalle | Pantalla Alertas con filtros por tipo, fecha y galpón | Detalle del galpón y Panel general |
| Actualizar | "Editar" en el detalle | "Tomar" (en atención) y "Marcar atendida" | Al registrar una acción, las alertas del galpón quedan atendidas |
| Eliminar | "Eliminar" en el detalle, con confirmación | Al eliminar su galpón | Al eliminar su galpón |

### Otras funciones
- **Simulador de lecturas:** fija valores de temperatura y humedad en el servidor para provocar alertas ("Forzar alerta crítica" y "Restablecer").
- **Umbrales configurables** de advertencia y crítico (DataStore), con validación de coherencia.
- **Contactos** de los supervisores responsables (desde ms-usuarios).
- **Recursos nativos:** notificaciones (Android 13+), cámara y galería para la evidencia de las acciones, y el marcador telefónico.
- **Clima exterior (API externa Open-Meteo):** tarjeta en el Panel general con la temperatura, humedad y viento actuales de la zona de los fundos (Melipilla), la máxima del día y un **aviso preventivo** cuando el pronóstico supera los umbrales configurados.

---

## 4. Endpoints utilizados

Desde el emulador, el computador se ve como `10.0.2.2` (configurado en `data/remote/ApiConfig.kt`).
Todas las llamadas se hacen con **Retrofit + Gson** (`data/remote/RetrofitClient.kt`).

### Microservicio ms-usuarios — `http://10.0.2.2:8081`
| Método | Endpoint | Uso en la app |
|---|---|---|
| POST | `/api/usuarios/login` | LoginScreen |
| GET | `/api/usuarios?rol=SUPERVISOR` | Contactos |
| GET | `/api/usuarios?rol=OPERARIO` | Formulario de galpón (selector de operario) |
| GET | `/api/usuarios/{usuario}` | Responsables en el detalle del galpón |
| GET | `/api/usuarios` | Pantalla Usuarios (administrador) |
| POST | `/api/usuarios` | Registrar trabajador (administrador) |
| PUT | `/api/usuarios/{usuario}` | Editar cuenta, cambiar rol o restablecer contraseña (administrador) |
| DELETE | `/api/usuarios/{usuario}` | Eliminar cuenta (administrador) |
| PUT | `/api/usuarios/{usuario}/perfil` | Perfil: editar nombre, teléfono y correo |
| PUT | `/api/usuarios/{usuario}/clave` | Perfil: cambiar contraseña (pide la actual) |
| POST | `/api/usuarios/recuperacion/solicitar` | Recuperar contraseña: pedir el código |
| POST | `/api/usuarios/recuperacion/restablecer` | Recuperar contraseña: código + contraseña nueva |

### Microservicio ms-monitoreo — `http://10.0.2.2:8082`
| Método | Endpoint | Uso en la app |
|---|---|---|
| GET | `/api/galpones` | Sincronización de la lista de galpones |
| POST | `/api/galpones` | Crear galpón |
| PUT | `/api/galpones/{id}` | Editar galpón |
| DELETE | `/api/galpones/{id}` | Eliminar galpón (con su historial) |
| GET | `/api/galpones/lecturas` | Lectura actual de todos los galpones |
| POST | `/api/galpones/{id}/simular` | Simulador: fijar temperatura y humedad |
| DELETE | `/api/galpones/{id}/simular` | Simulador: restablecer |
| POST | `/api/mediciones` | Guardar cada medición |
| GET | `/api/alertas` | Copiar las alertas del servidor a Room |
| POST | `/api/alertas` | Crear alerta cuando cambia el estado |
| PUT | `/api/alertas/{id}/atencion` | Tomar / marcar atendida |
| GET | `/api/acciones` | Copiar las acciones del servidor a Room |
| POST | `/api/acciones` | Registrar acción correctiva |

### API externa Open-Meteo — `https://api.open-meteo.com`
| Método | Endpoint | Uso en la app |
|---|---|---|
| GET | `/v1/forecast?latitude=-33.6891&longitude=-71.2153&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m&hourly=temperature_2m,relative_humidity_2m&timezone=America/Santiago&forecast_days=1` | Tarjeta "Clima exterior" del Panel general |

Open-Meteo es gratuita y no requiere API key. Sus datos se muestran solo en pantalla: no se guardan en Room ni en los microservicios.
Datos del clima: [Open-Meteo.com](https://open-meteo.com) (licencia CC BY 4.0).

---

## 5. Pasos para ejecutar

### Requisitos
- Android Studio (con un emulador de Android 8.0 / API 26 o superior).
- JDK 17 o superior.
- MySQL (por ejemplo Laragon o XAMPP) con usuario `root` sin contraseña. Si usas otra contraseña, cámbiala en el `application.properties` de cada microservicio.

### 1) Levantar los microservicios
1. Inicia MySQL. Las bases `alertatemp_usuarios` y `alertatemp_monitoreo` se crean solas.
2. Abre `ms-usuarios` en IntelliJ (o VS Code) y ejecuta `UsuariosApplication` (puerto **8081**).
3. Abre `ms-monitoreo` y ejecuta `MonitoreoApplication` (puerto **8082**).
4. Al iniciar se cargan los 7 usuarios y 6 galpones de prueba que falten.

### 2) Ejecutar la app
1. Abre la carpeta `AlertaTemp` en Android Studio y espera el **Gradle Sync**.
2. Inicia un emulador con acceso a internet (lo necesita la API externa) y presiona **Run**.
3. Ingresa con alguno de estos usuarios (contraseña `Galpon123`):

| Usuario | Rol | Para probar |
|---|---|---|
| `operario1` | Operario | Galpones propios, registrar acciones, notificaciones |
| `supervisor1` | Supervisor | Panel general, clima exterior, alertas |
| `jefatura1` | Jefatura | CRUD de galpones, vista completa |
| `admin1` | Administrador | Pantalla Usuarios: registrar, editar y eliminar cuentas |

> En un celular físico, cambia `HOST` en `ApiConfig.kt` por la IP de tu PC y agrégala en `res/xml/network_security_config.xml`.

### 3) Pruebas unitarias
- Carpeta `app/src/test/java`, con JUnit 4, MockK y kotlinx-coroutines-test.
- Cubren ViewModels (sesión, recuperación de contraseña, perfil, usuarios, formulario de usuario, galpones, formulario de galpón, acciones, alertas, detalle, panel, simulador, ajustes, contactos y clima), Repositories (monitoreo, usuarios y clima), la capa remota (Retrofit y Fake) y la lógica de negocio (validadores, evaluador de estado e interpretación del clima).
- Ejecutar: clic derecho en `app/src/test/java` → **Run 'Tests in…' with Coverage**, o por consola `gradlew testDebugUnitTest`.
- Cobertura de la lógica (paquetes `data` y `ui.viewmodel`): **93 %** de líneas (`ui.viewmodel` 96 %, `data` 85 %). Se excluye de la medición el código que genera Room automáticamente (`*_Impl`), configurado en la sección *Code Coverage* de la configuración de tests · Evidencia: `docs/capturas/cobertura.png`

### 4) Generar el APK firmado
1. Completa `keystore/keystore.properties` (junto a la llave) con las contraseñas:
   ```properties
   storeFile=keystore/alertatemp.jks
   storePassword=...
   keyAlias=alertatemp
   keyPassword=...
   ```
2. Ejecuta `gradlew assembleRelease` (la firma está configurada en `app/build.gradle.kts`, bloque `signingConfigs`).
3. `assembleRelease` deja el APK firmado en `app/build/outputs/apk/release/app-release.apk`. El que se entrega está en `app/release/app-release.apk` (generado con **Build → Generate Signed App Bundle or APK**).

---

## 6. APK firmado y llave .jks

| Archivo | Ubicación en el repositorio |
|---|---|
| APK firmado | `app/release/app-release.apk` |
| Llave | `keystore/alertatemp.jks` (alias `alertatemp`) |
| Configuración de firma | `app/build.gradle.kts` (`signingConfigs.release`) y `keystore/keystore.properties` |

**Generación del APK firmado**

![APK firmado](docs/capturas/apk-firmado.png)

**Llave .jks**

![Llave jks](docs/capturas/jks.png)

**Verificación de la firma** (`apksigner verify --verbose --print-certs app/release/app-release.apk`, del Android SDK Build-Tools)

![Verificación de firma](docs/capturas/verificacion-firma.png)

> La llave y sus contraseñas se incluyen en el repositorio solo porque lo exige la evaluación. En una app real nunca se suben.

---

## Estructura del proyecto
```
com.example.appalertagalpones
├── MainActivity.kt              Crea BD, repositorios (Retrofit) y fábrica de ViewModels
├── data
│   ├── model                    Entidades Room y modelos: Galpon, Medicion, Alerta, AccionRegistrada, Usuario, Estado, ClimaExterior
│   ├── remote                   Retrofit: MonitoreoService, UsuariosService, OpenMeteoService, RetrofitClient, ApiConfig,
│   │                            RetrofitMonitoreoApi / FakeMonitoreoApi, manejo de errores de red
│   ├── MonitoreoRepository      Room como caché + escrituras en ms-monitoreo
│   ├── UsuariosRepository       Login y usuarios desde ms-usuarios
│   ├── ClimaRepository          API externa Open-Meteo
│   ├── PreferenciasRepository   DataStore: sesión y umbrales
│   └── FotoStorage              Evidencia en almacenamiento interno
├── ui
│   ├── navigation               AppRoutes + AppNavigation: Scaffold, TopAppBar, NavigationBar, Drawer
│   ├── screen                   Pantallas Compose (incluye GalponFormScreen)
│   ├── viewmodel                ViewModels con StateFlow, UiState y validarFormulario()
│   └── components               CampoTexto, SelectorDesplegable, GraficoLinea, ClimaExteriorCard
└── util                         Notificador, formatos
```
