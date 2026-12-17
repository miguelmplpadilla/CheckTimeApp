# CheckTime

Aplicación web de fichaje de horarios para empresas. Cada empleado inicia sesión con su correo y su contraseña y puede fichar la entrada, las pausas y la salida, consultar su historial, ver los festivos de la empresa, solicitar días libres y ver al resto del equipo.

| Parte | Tecnología |
|-------|------------|
| `backend/` | Java 17 · Spring Boot 4.2 · Spring Web MVC · Bean Validation · Firebase Admin SDK · Maven |
| `frontend/` | Angular 22 (componentes *standalone* y *signals*) · TypeScript 6 · SCSS · Firebase JS SDK · Vitest |
| Firebase | **Firestore** (base de datos) · **Authentication** (inicio de sesión con correo y contraseña, sin registro) |

---

## Capturas

**Fichaje**: reloj con el tiempo trabajado hoy, historial de entradas, pausas y salidas, y panel de notificaciones.

![Página de fichaje](docs/screenshots/fichaje.png)

**Calendario**: festivos del año por ámbito (nacional, autonómico y local), vacaciones del equipo, ubicación de la empresa y alta de festivos locales.

![Página de calendario](docs/screenshots/calendario.png)

**Vacaciones**: solicitud de días libres, lista de mis solicitudes y calendario con los días pedidos.

![Página de vacaciones](docs/screenshots/vacaciones.png)

**Equipo**: mi perfil y la lista de compañeros.

![Página de equipo](docs/screenshots/equipo.png)

---

## Índice

1. [Capturas](#capturas)
2. [Arrancar en local](#arrancar-en-local)
3. [Arquitectura](#arquitectura)
   - [Firebase: base de datos e inicio de sesión](#firebase-base-de-datos-e-inicio-de-sesión)
   - [Conectar un proyecto real de Firebase](#conectar-un-proyecto-real-de-firebase)
4. [Backend](#backend)
   - [Estructura](#estructura-del-backend)
   - [Configuración](#configuración)
   - [Módulo `clock` — Fichaje](#módulo-clock--fichaje)
   - [Módulo `holiday` — Festivos y municipios](#módulo-holiday--festivos-y-municipios)
   - [Módulo `company` — Ajustes de la empresa](#módulo-company--ajustes-de-la-empresa)
   - [Módulo `leave` — Días libres](#módulo-leave--días-libres)
   - [Módulo `team` — Empleados y perfil](#módulo-team--empleados-y-perfil)
   - [Módulo `notification` — Eventos y avisos](#módulo-notification--eventos-y-avisos)
   - [Gestión de errores](#gestión-de-errores)
   - [Datos de ejemplo](#datos-de-ejemplo)
5. [Frontend](#frontend)
   - [Estructura](#estructura-del-frontend)
   - [Páginas](#páginas)
   - [Componentes compartidos](#componentes-compartidos)
   - [Servicios HTTP](#servicios-http)
6. [Referencia de la API](#referencia-de-la-api)
7. [Tests](#tests)
8. [Limitaciones actuales](#limitaciones-actuales)

---

## Arrancar en local

Requisitos: **JDK 17** (backend), **Java 21 o superior** (emuladores de Firebase; con Homebrew, `brew install openjdk`) y **Node.js** con npm.

```bash
./start.sh   # emuladores de Firebase + backend + frontend (Ctrl+C para pararlo todo)
```

`start.sh` (con las funciones comunes de `scripts/env.sh`):

1. Arranca los **emuladores de Firebase** (Authentication en 9099, Firestore en 8081 y su interfaz web en **http://localhost:4000**) con el proyecto `demo-checktime`. Los datos se guardan en `.firebase-data/` al parar y se cargan al volver a arrancar.
2. Crea el **usuario de prueba** `empleado@checktime.local` / `checktime`. Puedes crear más en http://localhost:4000/auth.
3. Arranca el backend y espera a que responda.
4. Arranca el frontend.

Abre **http://localhost:4200** e inicia sesión con el usuario de prueba.

`firebase-tools` va como dependencia de desarrollo del frontend; si falta `frontend/node_modules`, el script ejecuta `npm install`.

---

## Arquitectura

```
                    ┌─────────────────────────────┐
                    │  Firebase Authentication    │
                    │  (correo y contraseña)      │
                    └──────▲───────────────▲──────┘
             inicia sesión │               │ verifica el token
                           │               │
┌──────────────────────┐  /api/** + token  ┌┴─────────────────────────┐  Admin SDK  ┌───────────┐
│  Angular (4200)      │ ────────────────► │  Spring Boot (8080)      │ ──────────► │ Firestore │
│  páginas + servicios │      proxy        │  controllers → services  │             └───────────┘
└──────────────────────┘                   └──────────┬───────────────┘
                                                      │ HTTP
                                                      ▼
                                           Nager.Date (festivos de España)
```

- El frontend solo pinta la interfaz y gestiona el inicio de sesión. Todos los datos y las reglas de negocio están en el backend: **el navegador nunca accede a Firestore** (las reglas de `firestore.rules` lo prohíben todo; el Admin SDK del backend se las salta).
- En desarrollo, `frontend/proxy.conf.json` redirige `/api` a `http://localhost:8080`. Por eso el frontend usa rutas relativas (`/api/clock`, …) y no hace falta CORS.
- El backend se organiza **por funcionalidad** (`clock`, `holiday`, `leave`, …). Cada paquete tiene su controller (REST), su service (lógica), su modelo, su repositorio de Firestore y sus *records* de respuesta (`*View`, `*Status`…).
- Todas las fechas y horas del backend salen de un único bean `java.time.Clock` (`TimeConfig`). En los tests se sustituye por un reloj controlable.

### Firebase: base de datos e inicio de sesión

**Inicio de sesión.** Solo con **correo y contraseña** y **sin registro**: no hay pantalla ni endpoint para crear cuentas. Las cuentas las crea la empresa en la consola de Firebase (*Authentication › Users › Add user*).

1. El frontend (`AuthService`) inicia sesión con el SDK de Firebase (`signInWithEmailAndPassword`). Firebase guarda la sesión en el navegador, así que sobrevive a recargar la página.
2. `authInterceptor` añade `Authorization: Bearer <idToken>` a cada llamada a `/api/**`. Firebase renueva el token solo antes de que caduque (dura una hora).
3. En el backend, `FirebaseAuthFilter` verifica el token con el Admin SDK y **rechaza con 401** si falta, si no es válido, si ha caducado, si es de otro proyecto o si no se inició sesión con correo y contraseña (por ejemplo, una sesión anónima). Deja el `uid` y el correo en la petición, y los servicios los leen con `CurrentUser`.
4. Si el backend responde 401, el frontend cierra la sesión y vuelve al login.
5. La primera vez que alguien entra, se crea su ficha de empleado vacía, con el `uid` de Firebase como id.

La única ruta de `/api` sin token es `GET /api/employees/{id}/photo`, porque las fotos se cargan con `<img src>` y el navegador no puede enviar la cabecera.

**Firestore.** Colecciones:

| Colección | Documento | Contenido |
|-----------|-----------|-----------|
| `employees` | `{uid}` | Ficha del empleado: correo, nombre, apellidos, puesto, tipo y versión de la foto. Los compañeros de ejemplo usan ids `demo-*` |
| `employees/{uid}/workSessions` | automático | Tramos de fichaje de cada empleado, con sus pausas dentro (`pauses: [{startedAt, endedAt}]`) |
| `employeePhotos` | `{uid}` | La imagen (`Blob`) y su tipo. Va aparte para que la lista del equipo no descargue las fotos |
| `leaveRequests` | automático | Solicitudes de días libres. Las fechas son texto `YYYY-MM-DD` y `years` guarda los años que toca, para buscar por año |
| `localHolidays` | `{municipio}_{fecha}` | Festivos locales; el id impide repetir día en el mismo municipio |
| `notifications` | automático | Eventos y avisos |
| `settings` | `company` | Municipio de la empresa |

Todas las consultas usan índices de un solo campo, que Firestore crea solo: **no hace falta crear índices compuestos**. Lo que no se puede filtrar así (por ejemplo, el tipo de notificación o el empleado de una solicitud) se filtra en memoria, porque son pocos datos. Fichar, pausar, reanudar y parar se hacen en **transacciones**, para que dos clics seguidos no abran dos fichajes.

Un documento de Firestore no puede pasar de 1 MiB, así que **las fotos de perfil tienen un máximo de 1 MB**.

### Conectar un proyecto real de Firebase

1. Crea un proyecto en la [consola de Firebase](https://console.firebase.google.com) y, dentro, una base de datos **Firestore**.
2. **Authentication › Sign-in method**: activa solo **Correo electrónico/contraseña**.
3. **Para que nadie pueda registrarse**: activa *Identity Platform* (Authentication › Settings) y, en *User actions*, desmarca **Enable create (sign-up)**. Sin esto, alguien con la `apiKey` (que es pública) podría crear una cuenta llamando directamente a la API de Firebase. Las cuentas se crean desde *Authentication › Users › Add user*.
4. Despliega las reglas que bloquean el acceso desde el navegador: `frontend/node_modules/.bin/firebase login` y después `frontend/node_modules/.bin/firebase deploy --only firestore:rules --project <id>`.
5. **Frontend**: en *Configuración del proyecto › Tus apps*, registra una app web y copia `apiKey` y `appId` en `frontend/src/environments/environment.ts` (el proyecto `check-time-5b38f` ya está puesto). No son secretos.
6. **Backend**: en *Configuración del proyecto › Cuentas de servicio*, genera una clave privada (un JSON) y guárdala **fuera del repositorio**, en `~/.config/checktime/firebase-key.json` (u otra ruta con `FIREBASE_CREDENTIALS`). Esa clave da acceso total a la base de datos: no la subas a Git ni la compartas.
7. Arranca:

```bash
./start.sh --firebase
```

Activa el perfil de Spring `firebase` (`application-firebase.properties`): proyecto real, sin emuladores y **sin datos de ejemplo**. El frontend usa la configuración de Angular `firebase`, que toma `environment.ts`. Los tests siguen yendo siempre contra los emuladores.

---

## Backend

### Estructura del backend

```
backend/
├── pom.xml
├── mvnw, mvnw.cmd                      # Maven wrapper
└── src/
    ├── main/
    │   ├── java/com/checktime/
    │   │   ├── BackendApplication.java # punto de entrada Spring Boot
    │   │   ├── TimeConfig.java         # bean Clock (hora del sistema)
    │   │   ├── UploadErrors.java       # error 413 si una subida supera el límite
    │   │   ├── firebase/               # conexión con Firebase (FirebaseConfig) y utilidades de Firestore
    │   │   ├── auth/                   # FirebaseAuthFilter (verifica el token) y CurrentUser
    │   │   ├── clock/                  # fichaje
    │   │   ├── company/                # ajustes de empresa (municipio)
    │   │   ├── holiday/                # festivos y catálogo de municipios
    │   │   ├── leave/                  # solicitudes de días libres
    │   │   ├── notification/           # eventos y avisos
    │   │   └── team/                   # empleados, perfil y fotos
    │   └── resources/
    │       ├── application.properties
    │       └── data/municipios.tsv     # 8.132 municipios del INE (2026)
    └── test/
        ├── java/com/checktime/...      # tests de cada servicio (support/: base común de los tests)
        └── resources/application.properties  # emulador, proyecto demo-checktime-test
```

### Configuración

`backend/src/main/resources/application.properties`:

| Propiedad | Valor | Para qué sirve |
|-----------|-------|----------------|
| `server.port` | `8080` | Puerto HTTP |
| `checktime.firebase.project-id` | `${FIREBASE_PROJECT_ID:demo-checktime}` | Proyecto de Firebase |
| `checktime.firebase.credentials-file` | `${FIREBASE_CREDENTIALS:}` | JSON de la cuenta de servicio (solo sin emuladores) |
| `checktime.firebase.firestore-emulator-host` | `${FIRESTORE_EMULATOR_HOST:127.0.0.1:8081}` | Emulador de Firestore; vacío para usar el proyecto real |
| `checktime.firebase.auth-emulator-host` | `${FIREBASE_AUTH_EMULATOR_HOST:127.0.0.1:9099}` | Emulador de Authentication; vacío para usar el proyecto real |
| `checktime.demo-data` | `true` | Carga compañeros, notificaciones y vacaciones de ejemplo si no hay datos |
| `checktime.company.default-municipality` | `46250` | Municipio por defecto (código INE; 46250 = Valencia) |
| `checktime.leave.approver-name` | `tu responsable` | Nombre de quien aprueba las solicitudes (provisional) |
| `checktime.holidays.nager-url` | `https://date.nager.at` (por defecto) | URL de la API de festivos |
| `spring.servlet.multipart.max-file-size` | `2MB` | Límite de subida (el servicio exige además ≤ 1 MB para fotos) |

---

### Módulo `clock` — Fichaje

Gestiona la jornada de **cada empleado**: fichar, pausar, reanudar y desfichar. Cada uno solo ve y modifica sus propios fichajes.

**Modelo de datos**

- **`WorkSession`** (`employees/{uid}/workSessions`): un tramo de trabajo desde que se ficha (*play*) hasta que se desficha (*stop*). `endedAt == null` significa que la sesión sigue abierta. Contiene sus pausas, ordenadas por inicio.
  - `pause(now)`: abre una pausa. Falla si la sesión está cerrada o ya hay una pausa abierta.
  - `resume(now)`: cierra la pausa abierta. Falla si no hay ninguna.
  - `stop(now)`: cierra la pausa abierta (si la hay) y cierra la sesión.
  - `workedTime(now)`: duración de la sesión menos el tiempo de pausas. Si sigue abierta, cuenta hasta `now`.
- **`PauseInterval`**: inicio y fin de una pausa dentro de una sesión (se guarda dentro del documento de la sesión).

**Estados** (`ClockState`)

| Estado | Significado |
|--------|-------------|
| `IDLE` | Hoy aún no se ha fichado |
| `WORKING` | Hay una sesión abierta sin pausa |
| `PAUSED` | Hay una sesión abierta con una pausa abierta |
| `STOPPED` | Hoy se ha fichado al menos una vez y ahora no hay sesión abierta |

```
IDLE ──start──► WORKING ──pause──► PAUSED
                  ▲  │               │
                  │  └──resume◄──────┘
                  │  │
                  │  stop (también desde PAUSED; cierra la pausa)
                  │  ▼
                  └─start── STOPPED
```

**`ClockService`**

- `status()`: suma el tiempo trabajado de las sesiones que empezaron hoy. Si hay una sesión abierta que empezó ayer (turno que cruza la medianoche), también la cuenta. Devuelve `ClockStatus(state, workedMillis, pauseMillis)`, donde `pauseMillis` es la duración de la pausa en curso.
- `start()`: crea una `WorkSession`. Lanza `ClockStateException` si ya hay una abierta.
- `pause()`, `resume()`, `stop()`: delegan en la sesión abierta. Lanzan `ClockStateException` si no hay ninguna.
- Las cuatro acciones se hacen en una transacción de Firestore (`WorkSessionRepository.startIfNoneOpen` y `updateOpen`).
- `history()`: toma las últimas 50 sesiones y las convierte en una lista de eventos (`ClockEvent`) del más reciente al más antiguo:
  - `CLOCK_IN`, `PAUSE_START`, `PAUSE_END` y `CLOCK_OUT`.
  - Cada evento lleva `endedAt` y `durationMillis`: cuánto duró el estado que ese evento inicia (trabajando, en pausa o desconectado hasta el siguiente fichaje). Si el estado sigue en curso, la duración llega hasta ahora y `endedAt` es `null`. La última salida tiene duración `null`.
  - Si se desficha estando en pausa, no se genera un `PAUSE_END` aparte: la pausa termina con la salida.

Los errores de estado se devuelven como **409 Conflict** con el mensaje en `detail`.

---

### Módulo `holiday` — Festivos y municipios

Combina tres fuentes de festivos: **nacionales**, **autonómicos** y **locales**.

- **`MunicipalityCatalog`**: carga en memoria `data/municipios.tsv` (código INE, nombre, provincia, comunidad y código ISO 3166-2 de la comunidad, p. ej. `ES-VC`).
  - `displayName()` reordena los artículos que el INE pone al final: `"Rozas de Madrid, Las"` → `"Las Rozas de Madrid"`, `"Ametlla del Vallès, L'"` → `"L'Ametlla del Vallès"`. Funciona también con nombres bilingües (`"Alicante/Alacant"`).
  - `search(query, limit)`: búsqueda sin distinguir mayúsculas ni tildes (normalización Unicode NFD). Primero salen los que **empiezan** por el texto, después los más cortos y después por orden alfabético.
- **`PublicHolidaySource`** / **`NagerHolidaySource`**: obtiene los festivos de España de la API pública [Nager.Date](https://date.nager.at) (`/api/v3/PublicHolidays/{año}/ES`) y los guarda en caché por año en memoria. Cada festivo trae las comunidades en las que aplica (`counties`); si no trae ninguna, es nacional. Corrige algunos nombres que llegan en inglés. Si la API falla, lanza `HolidaySourceException` (→ **503**).
- **`LocalHoliday`** (`localHolidays/{municipio}_{fecha}`): festivos locales que introduce el usuario para un municipio. Como el id es municipio + fecha, no puede haber dos el mismo día.
- **`HolidayService.holidays(año, municipio)`**:
  1. Añade siempre los nacionales.
  2. Si se indica municipio, añade los autonómicos cuya comunidad coincide con la del municipio.
  3. Añade los festivos locales del municipio en ese año.
  4. Ordena por fecha y ámbito (`NATIONAL`, `REGIONAL`, `LOCAL`).
- `addLocal()` valida que el municipio exista y que no haya otro festivo local ese día.

---

### Módulo `company` — Ajustes de la empresa

- **`CompanySettingsRepository`** (documento `settings/company`): el código INE del municipio de la empresa. El municipio determina qué festivos autonómicos y locales se aplican.
- **`CompanyService.location()`**: devuelve el municipio guardado o, si no hay ninguno, el configurado por defecto (`checktime.company.default-municipality`).
- **`setLocation()`**: valida el código contra el catálogo y lo guarda.

---

### Módulo `leave` — Días libres

Solicitudes de vacaciones, días personales, mudanza o enfermedad.

- **`LeaveRequest`** (colección `leaveRequests`): id del empleado, tipo (`LeaveType`: `VACATION`, `PERSONAL`, `MOVING`, `SICK`), fechas de inicio y fin (incluidas), **días laborables** calculados al crearla, estado (`LeaveStatus`: `PENDING`, `APPROVED`, `REJECTED`), fecha de creación, mensaje opcional (≤ 500 caracteres) y nombre del aprobador en el momento de pedirla.
- **`LeaveService`**:
  - `count(inicio, fin)`: recorre el periodo día a día y separa fines de semana, festivos (según el municipio de la empresa, incluso si el periodo cruza de año) y días laborables. Devuelve `WorkingDays(calendarDays, workingDays, weekendDays, holidayDays)`. Rechaza rangos invertidos o de más de 366 días.
  - `request(...)`: valida el mensaje, exige al menos un día laborable, comprueba que **no se solape** con otra solicitud del mismo empleado (las rechazadas no cuentan) y la guarda como `PENDING`.
  - `forYear(año)`: solicitudes del usuario actual que tocan ese año.
  - `teamForYear(año)`: solicitudes no rechazadas de **todo el equipo** que tocan ese año, con el nombre del empleado y un indicador `mine`.
  - `approver()`: nombre del aprobador (de la configuración, de momento).
- **`LeaveRequestRepository`**: busca por los años que toca el periodo (`years` con `array-contains-any`) y filtra en memoria los solapes (`startDate <= fin AND endDate >= inicio`), el empleado y el estado.
- **`LeaveStartup`**: si `checktime.demo-data=true`, crea vacaciones de ejemplo para los compañeros de ejemplo.

> Por ahora no hay endpoint para aprobar o rechazar. La entidad ya tiene `approve()` y `reject()`.

---

### Módulo `team` — Empleados y perfil

- **`Employee`** (`employees/{uid}`): correo, nombre, apellidos, puesto (≤ 100 caracteres cada uno), tipo MIME de la foto y `photoVersion`. La imagen va aparte, en `employeePhotos/{uid}`.
  - `photoVersion` aumenta en cada cambio de foto y se añade a la URL (`?v=N`) para que el navegador no muestre una foto antigua de su caché.
- **`EmployeeService`**:
  - `me()` / `currentEmployee()`: perfil del usuario con la sesión iniciada. Si no existe, lo crea vacío (sin duplicados aunque lleguen varias peticiones a la vez).
  - `updateMe()`: valida nombre y apellidos (obligatorios) y puesto (opcional), y aplica `strip()` a todos.
  - `setMyPhoto()`: acepta JPG, PNG, WebP o GIF de hasta 1 MB (lo que cabe en un documento de Firestore).
  - `colleagues()`: todos los empleados menos el usuario actual, ordenados por nombre.
- **`TeamController`** sirve la foto en `GET /api/employees/{id}/photo` con `Cache-Control: max-age` de un año. Es seguro porque la URL cambia con la versión.

---

### Módulo `notification` — Eventos y avisos

- **`Notification`** (colección `notifications`): tipo (`EVENT` = evento con fecha futura, `NOTICE` = aviso o comunicado), título, mensaje y fecha.
- **`NotificationService.current()`**: devuelve hasta 20 eventos **próximos** (del más cercano al más lejano) y hasta 20 avisos **ya publicados** (del más reciente al más antiguo).

---

### Gestión de errores

Los errores se devuelven en formato **RFC 7807 (`ProblemDetail`)**. El frontend muestra el campo `detail`.

| Excepción | Código | Dónde |
|-----------|--------|-------|
| Sin sesión o token no válido | 401 Unauthorized | `FirebaseAuthFilter` |
| `ClockStateException` | 409 Conflict | `ClockController` |
| `IllegalArgumentException` | 400 Bad Request | controllers de `holiday`, `company`, `leave` y `team` |
| `HolidaySourceException` | 503 Service Unavailable | `HolidayController`, `LeaveController` |
| `MaxUploadSizeExceededException` | 413 Payload Too Large | `UploadErrors` (global, porque salta antes de llegar al controller) |
| Validación de `@Valid` (`@NotBlank`, `@Size`, `@Pattern`…) | 400 | Spring |

---

### Datos de ejemplo

Con `checktime.demo-data=true`, y solo si no existen ya, al arrancar se crean:

1. **`DemoTeam`**: seis compañeros con nombre y puesto (ids `demo-*`; no pueden iniciar sesión).
2. **`DemoNotifications`**: tres eventos futuros y dos avisos.
3. **`LeaveStartup`**: vacaciones de ejemplo (aprobadas y pendientes) para los compañeros.

El orden se controla con `@Order`: primero los compañeros y después las vacaciones.

---

## Frontend

### Estructura del frontend

```
frontend/
├── angular.json, package.json, tsconfig*.json
├── proxy.conf.json                 # /api → http://localhost:8080
├── public/favicon.ico
└── src/
    ├── index.html, main.ts, styles.scss
    ├── environments/               # configuración de Firebase (desarrollo: emuladores)
    └── app/
        ├── app.ts                  # solo <router-outlet>
        ├── app.config.ts           # HttpClient (con authInterceptor), router, locale "es"
        ├── app.routes.ts           # rutas (login público, el resto con authGuard)
        ├── auth/                   # AuthService, login, guards e interceptor
        ├── layout/shell.ts         # layout con sesión: barra lateral + <router-outlet>
        ├── layout/sidebar.*        # navegación lateral, usuario y cerrar sesión
        ├── pages/fichaje-page.ts   # página de fichaje (reloj + notificaciones)
        ├── clock/                  # reloj, historial y su servicio
        ├── notifications/          # panel de notificaciones y su servicio
        ├── calendar/               # página de calendario, buscador de municipios, HolidayService
        ├── vacations/              # página de vacaciones, diálogo de solicitud, LeaveService
        ├── team/                   # página de equipo y TeamService
        └── shared/                 # calendarios, avatar, utilidades de fechas, paleta
```

Todo el frontend usa **componentes standalone**, **signals** (`signal`, `computed`, `effect`, `input`, `output`) y la sintaxis de control de flujo de Angular (`@if`, `@for`). La app está configurada en español (`LOCALE_ID = 'es'`) para que `DatePipe` formatee las fechas en castellano.

### Páginas

Rutas definidas en `app.routes.ts` (`/` y cualquier ruta desconocida redirigen a `/fichaje`). Todas menos `/login` exigen sesión (`authGuard`): sin ella se va al login con `?volver=<ruta>` y, al entrar, se vuelve a esa ruta.

| Ruta | Componente | Qué muestra |
|------|-----------|-------------|
| `/login` | `LoginPage` | Correo y contraseña. No hay opción de registrarse |
| `/fichaje` | `FichajePage` | `TimeClock` + `Notifications` |
| `/calendario` | `CalendarPage` | Festivos del año y vacaciones del equipo |
| `/vacaciones` | `VacationsPage` | Mis solicitudes de días libres |
| `/equipo` | `TeamPage` | Mi perfil y mis compañeros |

**`TimeClock`** (`clock/time-clock.ts`)
- Pide el estado al servidor y luego **cuenta en local**: guarda cuándo recibió el estado (`syncedAt`), actualiza un signal `now` cada segundo y suma la diferencia a `workedMillis` (si está trabajando) o a `pauseMillis` (si está en pausa). Así el contador avanza sin consultar al servidor cada segundo.
- El botón principal cambia según el estado: *play* (fichar o reanudar) o *pausa*. El botón de parar solo aparece con un fichaje en curso.
- Después de cada acción recarga el historial.

**`ClockHistory`** (`clock/clock-history.ts`)
- Agrupa los eventos por día y muestra la etiqueta (Entrada, Inicio de pausa…), el estado resultante (Trabajando, En pausa, Desconectado) y su duración. El estado en curso sigue sumando tiempo en directo.

**`Notifications`**: lista de próximos eventos y avisos.

**`CalendarPage`** (`calendar/calendar-page.ts`)
- Carga el municipio de la empresa y los festivos del año, y permite cambiar de año.
- `MunicipalityPicker`: buscador con autocompletado (espera 200 ms, mínimo 2 letras, se maneja con teclado ↑ ↓ Enter Esc). Al elegir un municipio lo guarda como ubicación de la empresa.
- Permite añadir festivos locales (haciendo clic en un día del calendario y poniendo un nombre) y borrarlos.
- Marca los días laborables en los que alguien del equipo tiene vacaciones. El recuadro emergente dice quién, de qué tipo y en qué estado.

**`VacationsPage`** (`vacations/vacations-page.ts`)
- Calendario del año con mis días pedidos coloreados por estado (sin marcar fines de semana ni festivos), lista de solicitudes y total de días pendientes.
- Abre **`LeaveRequestDialog`**:
  - Dos `MiniCalendar` para elegir el inicio y el fin. Marcan festivos, bloquean los días ya pedidos y limitan el fin al día anterior a la siguiente solicitud existente.
  - Solo las bajas por enfermedad (`SICK`) admiten fechas pasadas.
  - Al elegir el rango pide al backend el recuento de días laborables y solo deja enviar si hay al menos uno.
  - Mensaje opcional de hasta 500 caracteres. Se cierra con Esc.
  - Al crear la solicitud, la página muestra un aviso con los días pedidos y quién tiene que aprobarla.

**`TeamPage`** (`team/team-page.ts`)
- Muestra y edita mi perfil (nombre, apellidos, puesto y foto). La foto se valida en el cliente (tipo y 1 MB) y se previsualiza con `URL.createObjectURL`, que se libera al cancelar o al salir de la página.
- Al guardar, primero actualiza el perfil y después sube o borra la foto (`concatMap`).
- Lista de compañeros con su avatar.

### Componentes compartidos

| Componente / fichero | Uso |
|----------------------|-----|
| `YearCalendar` | Calendario de 12 meses. Colorea festivos por ámbito (si un día tiene varios, gana el nacional), acepta marcas extra (`DayMark`) y muestra un recuadro emergente al pasar el ratón. Tiene modo `compact` y etiquetas para lectores de pantalla. |
| `MiniCalendar` | Selector de fecha de un mes con mínimo, máximo, días bloqueados, festivos y rango resaltado. Avisa con `yearShown` cuando se cambia de año, para cargar los festivos de ese año. |
| `Avatar` | Foto de perfil o, si no hay, iniciales sobre un color calculado a partir del nombre. |
| `dates.ts` | Utilidades de fechas `YYYY-MM-DD` en hora local (`parseIso`, `addDays`, `datesBetween`, `isWeekend`, `mondayOffset`…) para evitar desfases de zona horaria. |
| `_palette.scss` | Colores comunes. |

### Servicios HTTP

Cada servicio (`providedIn: 'root'`) envuelve `HttpClient` y define las interfaces TypeScript de las respuestas, que coinciden con los *records* Java:

| Servicio | Endpoints |
|----------|-----------|
| `ClockService` | `/api/clock`, `/api/clock/history`, `/start`, `/pause`, `/resume`, `/stop` |
| `NotificationService` | `/api/notifications` |
| `HolidayService` | `/api/municipalities`, `/api/holidays`, `/api/holidays/local`, `/api/company/location` |
| `LeaveService` | `/api/leave-requests` (+ `/team`, `/working-days`, `/approver`) |
| `TeamService` | `/api/team/me`, `/api/team/me/photo`, `/api/team/colleagues` |

---

## Referencia de la API

Todas las rutas cuelgan de `http://localhost:8080` y exigen `Authorization: Bearer <idToken de Firebase>` (salvo la foto de un empleado). Sin token válido responden **401**. Las fechas van en ISO-8601 (`YYYY-MM-DD` para días, instantes en UTC). Los ids son texto.

### Fichaje

| Método | Ruta | Acción | Respuesta |
|--------|------|--------|-----------|
| GET | `/api/clock` | Estado actual | `ClockStatus` |
| GET | `/api/clock/history` | Historial (últimas 50 sesiones) | `ClockEvent[]` |
| POST | `/api/clock/start` | Fichar | `ClockStatus` · 409 si ya hay fichaje |
| POST | `/api/clock/pause` | Pausar | `ClockStatus` · 409 si no se puede |
| POST | `/api/clock/resume` | Reanudar | `ClockStatus` · 409 si no hay pausa |
| POST | `/api/clock/stop` | Desfichar (cierra la pausa si la hay) | `ClockStatus` · 409 si no hay fichaje |

```json
// ClockStatus
{ "state": "WORKING", "workedMillis": 7200000, "pauseMillis": 0 }
```

### Festivos y municipios

| Método | Ruta | Parámetros / cuerpo | Respuesta |
|--------|------|---------------------|-----------|
| GET | `/api/municipalities` | `q` (texto) | `Municipality[]` (máx. 20) |
| GET | `/api/holidays` | `year` (1975–2100), `municipality` (opcional) | `Holiday[]` · 503 si Nager falla |
| POST | `/api/holidays/local` | `{ municipalityCode, date, name }` | `Holiday` (201) |
| DELETE | `/api/holidays/local/{id}` | — | 204 |

### Empresa

| Método | Ruta | Cuerpo | Respuesta |
|--------|------|--------|-----------|
| GET | `/api/company/location` | — | `Municipality` o 204 |
| PUT | `/api/company/location` | `{ municipalityCode }` | `Municipality` |

### Días libres

| Método | Ruta | Parámetros / cuerpo | Respuesta |
|--------|------|---------------------|-----------|
| GET | `/api/leave-requests` | `year` | `LeaveRequestView[]` (mías) |
| GET | `/api/leave-requests/team` | `year` | `TeamLeaveView[]` |
| GET | `/api/leave-requests/working-days` | `start`, `end` | `WorkingDays` |
| GET | `/api/leave-requests/approver` | — | `{ name }` |
| POST | `/api/leave-requests` | `{ type, startDate, endDate, message? }` | `LeaveRequestView` (201) |

### Equipo

| Método | Ruta | Cuerpo | Respuesta |
|--------|------|--------|-----------|
| GET | `/api/team/me` | — | `EmployeeView` |
| PUT | `/api/team/me` | `{ firstName, lastName, jobTitle }` | `EmployeeView` |
| PUT | `/api/team/me/photo` | `multipart/form-data` con `file` | `EmployeeView` |
| DELETE | `/api/team/me/photo` | — | `EmployeeView` |
| GET | `/api/team/colleagues` | — | `EmployeeView[]` |
| GET | `/api/employees/{id}/photo` | — | imagen · 404 si no tiene |

### Notificaciones

| Método | Ruta | Respuesta |
|--------|------|-----------|
| GET | `/api/notifications` | `{ upcomingEvents: NotificationItem[], notices: NotificationItem[] }` |

---

## Tests

```bash
./test.sh                     # backend: JUnit 5 + AssertJ contra los emuladores de Firebase
./test.sh -Dtest=ClockServiceTest
cd frontend && npm test       # Vitest + jsdom
```

**Backend** (`backend/src/test/java/com/checktime/`): tests de integración con `@SpringBootTest` contra el **emulador de Firestore**, con un proyecto propio (`demo-checktime-test`) para no tocar los datos de desarrollo. `test.sh` usa los emuladores si ya están arrancados (por ejemplo con `start.sh`) y, si no, los arranca solo mientras duran los tests. Para lanzarlos desde el IDE, arranca antes los emuladores.

Los tests heredan de `support/FirestoreTest`, que vacía el emulador antes de cada test y pone un usuario con la sesión iniciada distinto cada vez (`FakeCurrentUser`, que se puede cambiar con `user.signInAs(...)`).

| Test | Qué comprueba |
|------|---------------|
| `FirebaseAuthFilterTest` | 401 sin token, con token no válido, caducado o de otro proyecto, y con métodos que no son correo y contraseña; acceso con un token válido |
| `ClockServiceTest` | Estados del reloj, jornada con pausas y segundo fichaje, parar en pausa, transiciones no válidas, cambio de día, orden y duraciones del historial, fichajes separados por usuario |
| `LeaveServiceTest` | Recuento de días laborables, validaciones, solapes (solo con las mías), solicitudes que cruzan de año y solicitudes del equipo |
| `HolidayServiceTest` | Combinación de festivos nacionales, autonómicos y locales |
| `MunicipalityCatalogTest` | Carga del catálogo, nombres con artículo y búsqueda sin tildes |
| `CompanyServiceTest` | Municipio por defecto y cambio de ubicación |
| `EmployeeServiceTest` | Perfil, validaciones y fotos |
| `NotificationServiceTest` | Separación entre eventos próximos y avisos |
| `BackendApplicationTests` | Que el contexto de Spring arranca |

Para controlar el tiempo, `ClockServiceTest` usa un `MutableClock` (una subclase de `java.time.Clock` con `advance(Duration)`) y construye `ClockService` con él. Así se puede simular una jornada entera sin esperar:

```java
service.start();
clock.advance(Duration.ofHours(2));
service.pause();
clock.advance(Duration.ofMinutes(30));
assertThat(service.status().workedMillis()).isEqualTo(Duration.ofHours(2).toMillis());
```

**Frontend**: hay ficheros `*.spec.ts` junto a los componentes (`app`, `login-page`, `auth.interceptor`, `time-clock`, `notifications`, `calendar-page`, `vacations-page`, `team-page`). `auth/auth.testing.ts` tiene un `AuthService` falso para no depender de Firebase.

---

## Limitaciones actuales

- **No hay roles.** Cualquier empleado con sesión puede cambiar la ubicación de la empresa y los festivos locales.
- **Una sola empresa** (documento `settings/company`).
- **El aprobador es un texto de configuración** y no hay endpoint para aprobar o rechazar solicitudes.
- Las **notificaciones** solo existen como datos de ejemplo. Todavía no se pueden crear desde la app.
- Los festivos de Nager.Date se guardan en caché en memoria y se pierden al reiniciar. Sin conexión a internet no se pueden calcular los días laborables.
- Si se desactiva o se borra una cuenta en Firebase, su token sigue valiendo hasta que caduca (máximo una hora), porque el backend no consulta la revocación en cada petición.
- Los datos de la antigua base de datos H2 (`backend/data/`) no se migran a Firestore.
