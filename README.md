# CheckTime

Aplicación web de fichaje de horarios para empresas. Permite a cada empleado fichar la entrada, las pausas y la salida, consultar su historial, ver los festivos de la empresa, solicitar días libres y ver al resto del equipo.

| Parte | Tecnología |
|-------|------------|
| `backend/` | Java 17 · Spring Boot 4.2 · Spring Web MVC · Spring Data JPA (Hibernate) · Bean Validation · H2 · Maven |
| `frontend/` | Angular 22 (componentes *standalone* y *signals*) · TypeScript 6 · SCSS · Vitest |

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

Requisitos: **JDK 17** y **Node.js** con npm.

```bash
./start.sh   # arranca backend y frontend juntos (Ctrl+C para parar los dos)
```

`start.sh` busca el JDK 17 (Homebrew o `/usr/libexec/java_home`), arranca el backend, espera a que `GET /api/clock` responda y después arranca el frontend.

O por separado:

```bash
# Backend (http://localhost:8080)
cd backend
JAVA_HOME=/opt/homebrew/opt/openjdk@17 ./mvnw spring-boot:run

# Frontend (http://localhost:4200)
cd frontend
npm install   # solo la primera vez
npm start
```

Abre **http://localhost:4200**.

---

## Arquitectura

```
┌──────────────────────┐   /api/**   ┌──────────────────────────┐   JPA   ┌──────────────┐
│  Angular (4200)      │ ──────────► │  Spring Boot (8080)      │ ──────► │  H2 (fichero) │
│  páginas + servicios │   proxy     │  controllers → services  │         │  backend/data │
└──────────────────────┘             └──────────┬───────────────┘         └──────────────┘
                                                │ HTTP
                                                ▼
                                     Nager.Date (festivos de España)
```

- El frontend solo pinta la interfaz. Todos los datos y las reglas de negocio están en el backend.
- En desarrollo, `frontend/proxy.conf.json` redirige `/api` a `http://localhost:8080`. Por eso el frontend usa rutas relativas (`/api/clock`, …) y no hace falta CORS.
- El backend se organiza **por funcionalidad** (`clock`, `holiday`, `leave`, …). Cada paquete tiene su controller (REST), su service (lógica y transacciones), sus entidades JPA, sus repositorios y sus *records* de respuesta (`*View`, `*Status`…).
- Todas las fechas y horas del backend salen de un único bean `java.time.Clock` (`TimeConfig`). En los tests se sustituye por un reloj controlable.

---

## Backend

### Estructura del backend

```
backend/
├── pom.xml
├── mvnw, mvnw.cmd                      # Maven wrapper
├── data/                               # base de datos H2 (se crea al arrancar)
└── src/
    ├── main/
    │   ├── java/com/checktime/
    │   │   ├── BackendApplication.java # punto de entrada Spring Boot
    │   │   ├── TimeConfig.java         # bean Clock (hora del sistema)
    │   │   ├── UploadErrors.java       # error 413 si una subida supera el límite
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
        ├── java/com/checktime/...      # tests de cada servicio
        └── resources/application.properties  # H2 en memoria para tests
```

### Configuración

`backend/src/main/resources/application.properties`:

| Propiedad | Valor | Para qué sirve |
|-----------|-------|----------------|
| `server.port` | `8080` | Puerto HTTP |
| `spring.datasource.url` | `jdbc:h2:file:./data/checktime;AUTO_SERVER=TRUE` | H2 guardada en fichero: los datos persisten entre reinicios |
| `spring.jpa.hibernate.ddl-auto` | `update` | Hibernate crea y actualiza las tablas a partir de las entidades |
| `spring.h2.console.enabled` | `true` | Consola web de H2 en `/h2-console` (usuario `sa`, sin contraseña) |
| `checktime.demo-data` | `true` | Carga compañeros, notificaciones y vacaciones de ejemplo si no hay datos |
| `checktime.company.default-municipality` | `46250` | Municipio por defecto (código INE; 46250 = Valencia) |
| `checktime.leave.approver-name` | `tu responsable` | Nombre de quien aprueba las solicitudes (provisional) |
| `checktime.holidays.nager-url` | `https://date.nager.at` (por defecto) | URL de la API de festivos |
| `spring.servlet.multipart.max-file-size` | `3MB` | Límite de subida (el servicio exige además ≤ 2 MB para fotos) |

---

### Módulo `clock` — Fichaje

Gestiona la jornada: fichar, pausar, reanudar y desfichar.

**Modelo de datos**

- **`WorkSession`** (tabla `work_session`): un tramo de trabajo desde que se ficha (*play*) hasta que se desficha (*stop*). `endedAt == null` significa que la sesión sigue abierta. Contiene sus pausas (`@OneToMany`, cascada, ordenadas por inicio).
  - `pause(now)`: abre una pausa. Falla si la sesión está cerrada o ya hay una pausa abierta.
  - `resume(now)`: cierra la pausa abierta. Falla si no hay ninguna.
  - `stop(now)`: cierra la pausa abierta (si la hay) y cierra la sesión.
  - `workedTime(now)`: duración de la sesión menos el tiempo de pausas. Si sigue abierta, cuenta hasta `now`.
- **`PauseInterval`** (tabla `pause_interval`): inicio y fin de una pausa dentro de una sesión.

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
- **`LocalHoliday`** (tabla `local_holiday`): festivos locales que introduce el usuario para un municipio. Restricción única por municipio + fecha.
- **`HolidayService.holidays(año, municipio)`**:
  1. Añade siempre los nacionales.
  2. Si se indica municipio, añade los autonómicos cuya comunidad coincide con la del municipio.
  3. Añade los festivos locales del municipio en ese año.
  4. Ordena por fecha y ámbito (`NATIONAL`, `REGIONAL`, `LOCAL`).
- `addLocal()` valida que el municipio exista y que no haya otro festivo local ese día.

---

### Módulo `company` — Ajustes de la empresa

- **`CompanySettings`** (tabla `company_settings`): una sola fila (`id = 1`) con el código INE del municipio de la empresa. El municipio determina qué festivos autonómicos y locales se aplican.
- **`CompanyService.location()`**: devuelve el municipio guardado o, si no hay ninguno, el configurado por defecto (`checktime.company.default-municipality`).
- **`setLocation()`**: valida el código contra el catálogo y lo guarda.

---

### Módulo `leave` — Días libres

Solicitudes de vacaciones, días personales, mudanza o enfermedad.

- **`LeaveRequest`** (tabla `leave_request`): empleado, tipo (`LeaveType`: `VACATION`, `PERSONAL`, `MOVING`, `SICK`), fechas de inicio y fin (incluidas), **días laborables** calculados al crearla, estado (`LeaveStatus`: `PENDING`, `APPROVED`, `REJECTED`), fecha de creación, mensaje opcional (≤ 500 caracteres) y nombre del aprobador en el momento de pedirla.
- **`LeaveService`**:
  - `count(inicio, fin)`: recorre el periodo día a día y separa fines de semana, festivos (según el municipio de la empresa, incluso si el periodo cruza de año) y días laborables. Devuelve `WorkingDays(calendarDays, workingDays, weekendDays, holidayDays)`. Rechaza rangos invertidos o de más de 366 días.
  - `request(...)`: valida el mensaje, exige al menos un día laborable, comprueba que **no se solape** con otra solicitud del mismo empleado (las rechazadas no cuentan) y la guarda como `PENDING`.
  - `forYear(año)`: solicitudes del usuario actual que tocan ese año.
  - `teamForYear(año)`: solicitudes no rechazadas de **todo el equipo** que tocan ese año, con el nombre del empleado y un indicador `mine`.
  - `approver()`: nombre del aprobador (de la configuración, de momento).
- **`LeaveRequestRepository`**: consultas JPQL para solapes (`startDate <= fin AND endDate >= inicio`) y para las solicitudes que tocan un año.
- **`LeaveStartup`**: al arrancar, asigna al usuario actual las solicitudes antiguas que no tenían empleado y, si `checktime.demo-data=true`, crea vacaciones de ejemplo para los compañeros.

> Por ahora no hay endpoint para aprobar o rechazar. La entidad ya tiene `approve()` y `reject()`.

---

### Módulo `team` — Empleados y perfil

- **`Employee`** (tabla `employee`): nombre, apellidos, puesto (≤ 100 caracteres cada uno), foto (`@Lob`, carga perezosa), tipo MIME de la foto y `photoVersion`.
  - `currentUser` marca al empleado que usa la aplicación. **Es provisional** hasta que haya inicio de sesión.
  - `photoVersion` aumenta en cada cambio de foto y se añade a la URL (`?v=N`) para que el navegador no muestre una foto antigua de su caché.
- **`EmployeeService`**:
  - `me()`: perfil del usuario actual. Si no existe, lo crea vacío.
  - `updateMe()`: valida nombre y apellidos (obligatorios) y puesto (opcional), y aplica `strip()` a todos.
  - `setMyPhoto()`: acepta JPG, PNG, WebP o GIF de hasta 2 MB.
  - `colleagues()`: todos los empleados menos el usuario actual, ordenados por nombre.
- **`TeamController`** sirve la foto en `GET /api/employees/{id}/photo` con `Cache-Control: max-age` de un año. Es seguro porque la URL cambia con la versión.

---

### Módulo `notification` — Eventos y avisos

- **`Notification`** (tabla `notification`): tipo (`EVENT` = evento con fecha futura, `NOTICE` = aviso o comunicado), título, mensaje y fecha.
- **`NotificationService.current()`**: devuelve hasta 20 eventos **próximos** (del más cercano al más lejano) y hasta 20 avisos **ya publicados** (del más reciente al más antiguo).

---

### Gestión de errores

Los errores se devuelven en formato **RFC 7807 (`ProblemDetail`)**. El frontend muestra el campo `detail`.

| Excepción | Código | Dónde |
|-----------|--------|-------|
| `ClockStateException` | 409 Conflict | `ClockController` |
| `IllegalArgumentException` | 400 Bad Request | controllers de `holiday`, `company`, `leave` y `team` |
| `HolidaySourceException` | 503 Service Unavailable | `HolidayController`, `LeaveController` |
| `MaxUploadSizeExceededException` | 413 Payload Too Large | `UploadErrors` (global, porque salta antes de llegar al controller) |
| Validación de `@Valid` (`@NotBlank`, `@Size`, `@Pattern`…) | 400 | Spring |

---

### Datos de ejemplo

Con `checktime.demo-data=true`, y solo si no hay datos previos, al arrancar se crean:

1. **`DemoTeam`**: seis compañeros con nombre y puesto.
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
    └── app/
        ├── app.ts / app.html       # layout: barra lateral + <router-outlet>
        ├── app.config.ts           # HttpClient, router, locale "es"
        ├── app.routes.ts           # rutas
        ├── layout/sidebar.*        # navegación lateral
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

Rutas definidas en `app.routes.ts` (`/` y cualquier ruta desconocida redirigen a `/fichaje`):

| Ruta | Componente | Qué muestra |
|------|-----------|-------------|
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
- Muestra y edita mi perfil (nombre, apellidos, puesto y foto). La foto se valida en el cliente (tipo y 2 MB) y se previsualiza con `URL.createObjectURL`, que se libera al cancelar o al salir de la página.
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

Todas las rutas cuelgan de `http://localhost:8080`. Las fechas van en ISO-8601 (`YYYY-MM-DD` para días, instantes en UTC).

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
cd backend && ./mvnw test     # JUnit 5 + AssertJ, H2 en memoria
cd frontend && npm test       # Vitest + jsdom
```

**Backend** (`backend/src/test/java/com/checktime/`): tests de integración con `@SpringBootTest` y `@Transactional` (cada test se deshace al terminar) sobre una H2 en memoria (`src/test/resources/application.properties`).

| Test | Qué comprueba |
|------|---------------|
| `ClockServiceTest` | Estados del reloj, jornada con pausas y segundo fichaje, parar en pausa, transiciones no válidas, cambio de día, orden y duraciones del historial |
| `LeaveServiceTest` | Recuento de días laborables, validaciones, solapes y solicitudes del equipo |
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

**Frontend**: hay ficheros `*.spec.ts` junto a los componentes (`app`, `time-clock`, `notifications`, `calendar-page`, `vacations-page`, `team-page`).

---

## Limitaciones actuales

- **No hay inicio de sesión.** El "usuario actual" es el empleado marcado con `currentUser = true`, y todos los fichajes son de una sola persona (`WorkSession` no tiene empleado).
- **Una sola empresa** (`CompanySettings` con `id = 1`).
- **El aprobador es un texto de configuración** y no hay endpoint para aprobar o rechazar solicitudes.
- Las **notificaciones** solo existen como datos de ejemplo. Todavía no se pueden crear desde la app.
- Los festivos de Nager.Date se guardan en caché en memoria y se pierden al reiniciar. Sin conexión a internet no se pueden calcular los días laborables.
- H2 en fichero sirve para desarrollo. En producción habría que usar otra base de datos.
