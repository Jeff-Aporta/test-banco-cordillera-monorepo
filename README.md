# Banco Cordillera — Transferencias

Corte vertical de transferencias: servidor (Java 21, Spring Boot 3, WebFlux) y pantalla web (Angular 22).

## Requisitos

- JDK 21 (`JAVA_HOME` apuntando a él). Maven no hace falta: el proyecto trae `backend/mvnw`.
- Node.js 22 o superior y npm 11.
- Chrome o Edge y k6.

## Instalar

```powershell
cd frontend
npm ci
npx playwright install chromium
```

## Ejecutar

```powershell
# Servidor (puerto 8080)
cd backend
.\mvnw.cmd spring-boot:run        # Linux/macOS: ./mvnw spring-boot:run

# Pantalla (puerto 4200)
cd frontend
npm start
```

Pantalla: http://localhost:4200/transferencias

## Probar

Un solo comando:

```powershell
powershell -ExecutionPolicy Bypass -File .\pruebas.ps1   # Windows
./pruebas.sh                                             # Linux, macOS o Git Bash
```

## Rendimiento

`k6 run perf/transferencias.js` con el servidor arriba: POST p95 129,53 ms y GET p95 124,34 ms (perf/RESULTADOS.md).
