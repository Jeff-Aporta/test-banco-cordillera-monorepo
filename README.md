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

## Evidencias

Pruebas automáticas en verde con `pruebas.ps1`:

![Pruebas](evidencias/pruebas-consola.png)

Colección de Postman ejecutada completa con newman (79 de 79):

![Postman](evidencias/postman-runner.png)

Pantalla Transferencias en escritorio:

![Escritorio](evidencias/pantalla-escritorio.png)

Pantalla Transferencias a 360 px:

![Móvil](evidencias/pantalla-movil.png)

Paso de confirmación con monto, GMF y débito total:

![Confirmación](evidencias/confirmacion-gmf.png)

Prueba de rendimiento con k6:

![k6](evidencias/k6.png)

Postman: importar `postman/Banco-Cordillera.postman_collection.json` y `postman/Banco-Cordillera-local.postman_environment.json`, elegir el entorno local, dejar el servidor arriba en el 8080 y ejecutar la colección con Runner.
