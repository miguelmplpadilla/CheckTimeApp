#!/usr/bin/env bash
# Arranca backend (8080) y frontend (4200) a la vez. Ctrl+C para pararlos los dos.
set -euo pipefail
cd "$(dirname "$0")"

if [[ -z "${JAVA_HOME:-}" ]]; then
  if [[ -d /opt/homebrew/opt/openjdk@17 ]]; then
    export JAVA_HOME=/opt/homebrew/opt/openjdk@17
  else
    export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
  fi
fi

trap 'echo; echo "Parando..."; kill 0' INT TERM EXIT

echo "Arrancando backend en http://localhost:8080 ..."
(cd backend && ./mvnw -q spring-boot:run) &

echo "Esperando al backend..."
until curl -sf http://localhost:8080/api/clock >/dev/null; do sleep 1; done
echo "Backend listo."

echo "Arrancando frontend en http://localhost:4200 ..."
(cd frontend && npm start) &

wait
