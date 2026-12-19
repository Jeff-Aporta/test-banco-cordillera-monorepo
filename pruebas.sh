#!/usr/bin/env bash
# #7 pruebas y rendimiento

set -uo pipefail

raiz="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
backend="$raiz/backend"
frontend="$raiz/frontend"
log="$raiz/target-pruebas.log"
pid_backend=""

escribir() { printf '[pruebas] %s\n' "$1"; }

detener_backend() {
    if [ -n "$pid_backend" ] && kill -0 "$pid_backend" 2>/dev/null; then
        escribir 'Deteniendo el backend…'
        kill "$pid_backend" 2>/dev/null
        wait "$pid_backend" 2>/dev/null
    fi
}
trap detener_backend EXIT

fallar() {
    escribir "FALLO (código $1). Log: $log"
    exit "$1"
}

if [ -z "${JAVA_HOME:-}" ]; then
    for candidato in /c/Program\ Files/Eclipse\ Adoptium/jdk-21* /usr/lib/jvm/*21*; do
        if [ -x "$candidato/bin/java" ]; then
            export JAVA_HOME="$candidato"
            break
        fi
    done
fi
if [ -z "${JAVA_HOME:-}" ] || [ ! -x "$JAVA_HOME/bin/java" ]; then
    escribir 'Falta JAVA_HOME (JDK 21). Instálalo con: winget install EclipseAdoptium.Temurin.21.JDK'
    fallar 1
fi
export PATH="$JAVA_HOME/bin:$PATH"
escribir "JAVA_HOME: $JAVA_HOME"

if [ ! -d "$frontend/node_modules" ]; then
    escribir 'Instalando dependencias del frontend (npm ci)…'
    (cd "$frontend" && npm ci) || fallar $?
fi

: > "$log"

escribir '1/3 · Pruebas unitarias del backend (./mvnw test)…'
# #5.1 prueba por regla y código
(cd "$backend" && ./mvnw test) 2>&1 | tee -a "$log" | tail -n 20
codigo=${PIPESTATUS[0]}
[ "$codigo" -eq 0 ] || fallar "$codigo"

escribir '2/3 · Pruebas unitarias del frontend (npm run test:ci)…'
# #10 validación cliente y servidor
(cd "$frontend" && npm run test:ci) 2>&1 | tee -a "$log" | tail -n 20
codigo=${PIPESTATUS[0]}
[ "$codigo" -eq 0 ] || fallar "$codigo"

escribir '3/3 · Pruebas e2e y accesibilidad (npm run e2e)…'
(cd "$backend" && ./mvnw -q spring-boot:run) > "$backend/target/backend-pruebas.out" 2>&1 &
pid_backend=$!

listo=0
for _ in $(seq 1 60); do
    sleep 2
    if curl -fsS http://localhost:8080/actuator/health > /dev/null 2>&1; then
        listo=1
        break
    fi
    if ! kill -0 "$pid_backend" 2>/dev/null; then
        break
    fi
done
if [ "$listo" -ne 1 ]; then
    escribir 'El backend no respondió en el puerto 8080.'
    tail -n 30 "$backend/target/backend-pruebas.out" 2>/dev/null
    fallar 1
fi
escribir 'Backend listo en el puerto 8080.'

# #7 revisión de accesibilidad
(cd "$frontend" && npm run e2e) 2>&1 | tee -a "$log" | tail -n 40
codigo=${PIPESTATUS[0]}
[ "$codigo" -eq 0 ] || fallar "$codigo"

detener_backend
pid_backend=""

escribir 'TODO EN VERDE'
exit 0
