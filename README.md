# CheckTime

Aplicación de fichaje de horarios para empresas.

- `backend/` — Java 17 + Spring Boot 4 (API REST, JPA, H2)
- `frontend/` — Angular 22

## Arrancar en local

```bash
./start.sh   # arranca backend y frontend juntos (Ctrl+C para parar)
```

O por separado:

```bash
# Backend (http://localhost:8080)
cd backend
JAVA_HOME=/opt/homebrew/opt/openjdk@17 ./mvnw spring-boot:run

# Frontend (http://localhost:4200, redirige /api al backend)
cd frontend
npm start
```

## API del reloj

| Método | Ruta                 | Acción                              |
|--------|----------------------|-------------------------------------|
| GET    | `/api/clock`         | Estado actual                       |
| POST   | `/api/clock/start`   | Fichar (play)                       |
| POST   | `/api/clock/pause`   | Pausar (solo 1er fichaje del día)   |
| POST   | `/api/clock/resume`  | Reanudar tras pausa                 |
| POST   | `/api/clock/stop`    | Desfichar (cierra la pausa si hay)  |
