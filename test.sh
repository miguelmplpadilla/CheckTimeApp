#!/usr/bin/env bash
# Tests del backend contra los emuladores de Firebase (proyecto demo-checktime-test, que se vacia en cada test).
# Si los emuladores ya estan arrancados (por ejemplo con start.sh), los usa; si no, los arranca solo para los tests.
# Los argumentos se pasan a Maven:  ./test.sh -Dtest=ClockServiceTest
set -euo pipefail
cd "$(dirname "$0")"
source ./scripts/env.sh

if curl -s -o /dev/null "http://$FIRESTORE_HOST/" && curl -s -o /dev/null "http://$AUTH_HOST/"; then
  (cd backend && ./mvnw test "$@")
else
  quoted_args=$(printf ' %q' "$@")
  firebase_cli emulators:exec --project demo-checktime-test "cd backend && ./mvnw test${quoted_args}"
fi
