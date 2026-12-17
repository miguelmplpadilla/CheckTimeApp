# Funciones y variables comunes de start.sh y test.sh. Se carga con `source`.

DEV_PROJECT="demo-checktime"
AUTH_HOST="127.0.0.1:9099"
FIRESTORE_HOST="127.0.0.1:8081"

# El backend usa el JDK 17.
if [[ -z "${JAVA_HOME:-}" ]]; then
  if [[ -d /opt/homebrew/opt/openjdk@17 ]]; then
    export JAVA_HOME=/opt/homebrew/opt/openjdk@17
  else
    export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
  fi
fi

# Los emuladores de Firebase necesitan Java 21 o superior.
emulator_java_home() {
  if [[ -n "${EMULATOR_JAVA_HOME:-}" ]]; then
    echo "$EMULATOR_JAVA_HOME"
  elif [[ -d /opt/homebrew/opt/openjdk ]]; then
    echo /opt/homebrew/opt/openjdk
  else
    /usr/libexec/java_home -v 21+ 2>/dev/null || {
      echo "Los emuladores de Firebase necesitan Java 21 o superior (brew install openjdk)" >&2
      exit 1
    }
  fi
}

# firebase-tools va como dependencia de desarrollo del frontend.
firebase_cli() {
  if [[ ! -x frontend/node_modules/.bin/firebase ]]; then
    echo "Instalando dependencias del frontend..." >&2
    (cd frontend && npm install) >&2
  fi
  PATH="$(emulator_java_home)/bin:$PATH" frontend/node_modules/.bin/firebase "$@"
}

start_emulators() {
  firebase_cli emulators:start --only auth,firestore "$@"
}

wait_for_emulators() {
  until curl -s -o /dev/null "http://$AUTH_HOST/" && curl -s -o /dev/null "http://$FIRESTORE_HOST/"; do sleep 1; done
}
