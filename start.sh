#!/usr/bin/env bash
# Arranca la app en local. Ctrl+C para pararlo todo.
#
#   ./start.sh             emuladores de Firebase (Auth 9099, Firestore 8081, UI 4000) + backend + frontend.
#                          Los datos de los emuladores se guardan en .firebase-data.
#   ./start.sh --firebase  proyecto real de Firebase (check-time-5b38f) + backend + frontend.
#                          Necesita la clave de la cuenta de servicio en FIREBASE_CREDENTIALS
#                          (por defecto ~/.config/checktime/firebase-key.json).
set -euo pipefail
cd "$(dirname "$0")"
source ./scripts/env.sh

MODE="emulators"
if [[ "${1:-}" == "--firebase" ]]; then MODE="firebase"; fi

if [[ "$MODE" == "firebase" ]]; then
  CREDENTIALS="${FIREBASE_CREDENTIALS:-$HOME/.config/checktime/firebase-key.json}"
  if [[ ! -f "$CREDENTIALS" ]]; then
    echo "No encuentro la clave de la cuenta de servicio en: $CREDENTIALS" >&2
    echo "Descárgala en Consola de Firebase > Configuración del proyecto > Cuentas de servicio" >&2
    echo "y guárdala ahí, o indica otra ruta con FIREBASE_CREDENTIALS=/ruta/clave.json" >&2
    exit 1
  fi
  if grep -q "TU_API_KEY\|TU_APP_ID" frontend/src/environments/environment.ts; then
    echo "Falta la configuración de la app web en frontend/src/environments/environment.ts" >&2
    exit 1
  fi
fi

trap 'echo; echo "Parando..."; kill 0' INT TERM EXIT

if [[ "$MODE" == "emulators" ]]; then
  DEV_EMAIL="empleado@checktime.local"
  DEV_PASSWORD="checktime"

  echo "Arrancando emuladores de Firebase (UI en http://localhost:4000) ..."
  import_args=()
  [[ -d .firebase-data ]] && import_args=(--import=.firebase-data)
  start_emulators --project "$DEV_PROJECT" ${import_args[@]+"${import_args[@]}"} --export-on-exit=.firebase-data &
  wait_for_emulators

  # No hay registro en la app: las cuentas se crean como en la consola de Firebase. Esta es la de desarrollo.
  curl -s -o /dev/null -X POST \
    "http://$AUTH_HOST/identitytoolkit.googleapis.com/v1/projects/$DEV_PROJECT/accounts" \
    -H "Authorization: Bearer owner" -H "Content-Type: application/json" \
    -d "{\"email\":\"$DEV_EMAIL\",\"password\":\"$DEV_PASSWORD\"}" || true

  echo "Arrancando backend en http://localhost:8080 ..."
  (cd backend && FIREBASE_PROJECT_ID="$DEV_PROJECT" ./mvnw -q spring-boot:run) &
else
  echo "Arrancando backend contra el proyecto real de Firebase ..."
  # Sin las variables de los emuladores: si existieran, los SDK de Google intentarian usarlos.
  (cd backend && env -u FIRESTORE_EMULATOR_HOST -u FIREBASE_AUTH_EMULATOR_HOST \
    SPRING_PROFILES_ACTIVE=firebase FIREBASE_CREDENTIALS="$CREDENTIALS" ./mvnw -q spring-boot:run) &
fi

echo "Esperando al backend..."
until curl -s -o /dev/null http://localhost:8080/api/clock; do sleep 1; done
echo "Backend listo."

echo "Arrancando frontend en http://localhost:4200 ..."
if [[ "$MODE" == "emulators" ]]; then
  (cd frontend && npm start) &
  echo
  echo "Usuario de prueba:  $DEV_EMAIL  /  $DEV_PASSWORD"
  echo "(más usuarios en http://localhost:4000/auth)"
  echo
else
  (cd frontend && npx ng serve --configuration firebase) &
  echo
  echo "Inicia sesión con una de las cuentas creadas en Firebase Authentication."
  echo
fi

wait
