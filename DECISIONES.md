# Registro de decisiones — DS-FS-20261218-cd77
Inicio: 14:31 · Fin de la Parte 1: 15:47 · Fin: 16:19

## Supuestos
| # | Supuesto | Por qué lo asumí | Qué cambiaría si es falso |
|---|---|---|---|
| S-01 | El día del tope diario es el día calendario de Colombia. | §4.3 no define el día y §6 usa UTC en servidor y UTC-5 en clientes. | El día se calcularía en UTC. |
| S-02 | Si una petición viola varias reglas, se responde la primera en el orden de §5.1, con el formato primero. | §4.2 no dice qué error prevalece. | Cambiaría el orden de validación. |
| S-03 | Las transferencias RECHAZADAS no se guardan. | §4.2 define el estado pero §5.1 solo describe la aprobación. | Se guardaría la fila sin sumarla al tope. |
| S-04 | `Idempotency-Key` es opcional en el servidor. | §4.2 no la menciona. | El servidor devolvería 400 sin ella. |
| S-05 | Las 60 históricas son anteriores a hoy y no consumen el tope de hoy. | §4.1 dice «30 días anteriores a hoy». | El cupo inicial de 4001237788 sería menor. |
| S-06 | Se permite transferir entre cuentas del mismo cliente. | El ejemplo de §4.2 va de 4001237788 a 4001239921, ambas de CLI-1001. | Se rechazaría con un código nuevo. |

## Decisiones
### D-01 Servidor: Java 21, Spring Boot 3 y WebFlux
- **Tema:** stack
- **Contexto:** §6 exige Java 17+, Spring Boot 3 y WebFlux.
- **Alternativas consideradas:** Java 17 (mínimo, sin mejoras de 21); Spring MVC (no cumple §6).
- **Decisión:** Java 21 con Spring Boot 3.5 y WebFlux.
- **Por qué:** cumple §6.
- **Consecuencias y trade-offs:** no se puede usar `block()`.
- **Dónde se ve:** `backend/pom.xml`.

### D-02 Acceso a datos con R2DBC
- **Tema:** datos
- **Contexto:** §6 exige WebFlux, así que el acceso a la base no debe bloquear.
- **Alternativas consideradas:** JPA/JDBC (bloqueante); `DatabaseClient` sin repositorios (más código).
- **Decisión:** Spring Data R2DBC, con `DatabaseClient` donde hace falta.
- **Por qué:** mantiene la pila reactiva.
- **Consecuencias y trade-offs:** sin ORM.
- **Dónde se ve:** `backend/src/main/java/co/cordillera/transferencias/persistencia/`.

### D-03 Base: H2 en memoria en modo PostgreSQL
- **Tema:** datos
- **Contexto:** §6 deja elegir la base; §4.2 menciona PostgreSQL 15.
- **Alternativas consideradas:** PostgreSQL 15 instalado (exige un servicio); Testcontainers (exige Docker).
- **Decisión:** H2 con `MODE=PostgreSQL` y `schema.sql` portable.
- **Por qué:** §7 pide probar con un solo comando.
- **Consecuencias y trade-offs:** no se probó contra PostgreSQL real.
- **Dónde se ve:** `backend/src/main/resources/application.yml` y `schema.sql`.

### D-04 Montos en BIGINT y fechas en TIMESTAMP UTC
- **Tema:** datos
- **Contexto:** §4.2: pesos enteros; §6: base en UTC y clientes en UTC-5.
- **Alternativas consideradas:** NUMERIC (admite decimales); TIMESTAMP WITH TIME ZONE (mezcla zonas).
- **Decisión:** `BIGINT` y `TIMESTAMP` en UTC, convertido a hora de Colombia al responder.
- **Por qué:** cumple §4.2 y §6.
- **Consecuencias y trade-offs:** hay que convertir de zona.
- **Dónde se ve:** `backend/src/main/resources/schema.sql` y `backend/src/main/java/co/cordillera/transferencias/dominio/CalendarioColombia.java`.

### D-05 Una transacción reactiva por transferencia
- **Tema:** arquitectura
- **Contexto:** §5.1: débito y abono en una sola operación atómica.
- **Alternativas consideradas:** una transacción por sentencia (no es atómico); compensar a mano (más código).
- **Decisión:** `TransactionalOperator` con todo el caso de uso dentro.
- **Por qué:** un error revierte todo.
- **Consecuencias y trade-offs:** dentro solo caben operaciones reactivas.
- **Dónde se ve:** `backend/src/main/java/co/cordillera/transferencias/dominio/ServicioTransferencias.java`.

### D-06 Bloqueo de las dos cuentas en orden de id
- **Tema:** patrón
- **Contexto:** §6: transferencias simultáneas desde la misma cuenta.
- **Alternativas consideradas:** versionado optimista (reintentos); solo UPDATE condicional (no protege el tope).
- **Decisión:** `SELECT … FOR UPDATE` de ambas cuentas con `ORDER BY id`.
- **Por qué:** un orden único evita interbloqueos.
- **Consecuencias y trade-offs:** las operaciones de una cuenta se serializan.
- **Dónde se ve:** `backend/src/main/java/co/cordillera/transferencias/persistencia/EscrituraCuentas.java`.

### D-07 Débito con UPDATE condicional
- **Tema:** patrón
- **Contexto:** §6: el saldo nunca queda negativo.
- **Alternativas consideradas:** leer, restar en Java y escribir (carrera); solo el bloqueo (sin segunda barrera).
- **Decisión:** `UPDATE … WHERE saldo_disponible >= :debito` y `CHECK (saldo_disponible >= 0)`.
- **Por qué:** la base impide el saldo negativo.
- **Consecuencias y trade-offs:** hay que comprobar las filas afectadas.
- **Dónde se ve:** `backend/src/main/java/co/cordillera/transferencias/persistencia/EscrituraCuentas.java`.

### D-08 Idempotencia con Idempotency-Key
- **Tema:** seguridad
- **Contexto:** §2 y líneas 11 a 22: una transferencia se debitó tres veces.
- **Alternativas consideradas:** no hacer nada (causó el incidente); deduplicar en memoria (no sirve con dos réplicas, §4.2).
- **Decisión:** `Idempotency-Key` con `UNIQUE (id_cliente, clave_idempotencia)`; otro cuerpo con la misma clave da 422 `CLAVE_IDEMPOTENCIA_REUTILIZADA`.
- **Por qué:** la base impide el doble débito.
- **Consecuencias y trade-offs:** un código más que los de §4.2.
- **Dónde se ve:** `backend/src/main/resources/schema.sql` y `backend/src/test/java/co/cordillera/transferencias/PruebasIdempotencia.java`.

### D-09 GMF entero: (monto * 4 + 500) / 1000
- **Tema:** diseño
- **Contexto:** §4.3: 4 por mil redondeado al peso, las mitades suben.
- **Alternativas consideradas:** `BigDecimal` con `HALF_UP`; coma flotante.
- **Decisión:** aritmética `long`, cero si la cuenta origen está exenta.
- **Por qué:** da 3.400 para 850.000, como §4.2.
- **Consecuencias y trade-offs:** misma fórmula en cliente y servidor.
- **Dónde se ve:** `backend/src/main/java/co/cordillera/transferencias/dominio/Gmf.java` y `frontend/src/app/core/gmf.ts`.

### D-10 Orden fijo de las reglas
- **Tema:** diseño
- **Contexto:** una petición puede violar varias reglas (S-02).
- **Alternativas consideradas:** devolver el error más grave; evaluar en paralelo.
- **Decisión:** el orden de §5.1, con `VALIDACION` primero.
- **Por qué:** la respuesta es determinista.
- **Consecuencias y trade-offs:** el orden queda fijado por pruebas.
- **Dónde se ve:** `ServicioTransferencias.java` y `backend/src/test/java/co/cordillera/transferencias/PruebasReglas.java`.

### D-11 Tope diario por día de Colombia, calculado en la base
- **Tema:** datos
- **Contexto:** §4.1: tope de 5.000.000; §4.3: el GMF no cuenta; §6: base en UTC.
- **Alternativas consideradas:** día UTC; contador guardado en la cuenta.
- **Decisión:** sumar los montos EXITOSOS del intervalo UTC del día de Colombia.
- **Por qué:** respeta S-01 y el dato siempre es el real.
- **Consecuencias y trade-offs:** una suma por transferencia.
- **Dónde se ve:** `backend/src/main/java/co/cordillera/transferencias/persistencia/TransferenciaRepositorio.java` y `backend/src/test/java/co/cordillera/transferencias/PruebasTopeDiario.java`.

### D-12 No se persisten las RECHAZADAS
- **Tema:** datos
- **Contexto:** §4.2 define `RECHAZADA` (S-03).
- **Alternativas consideradas:** guardar cada rechazo; solo registrarlo en el log.
- **Decisión:** solo se guardan las EXITOSAS.
- **Por qué:** §4.3 define el tope sobre transferencias exitosas.
- **Consecuencias y trade-offs:** el historial no muestra rechazos.
- **Dónde se ve:** `ServicioTransferencias.java`.

### D-13 Mismos mensajes en cliente y servidor
- **Tema:** diseño
- **Contexto:** §5.2: mensajes coherentes con el servidor.
- **Alternativas consideradas:** textos propios del cliente; mostrar solo el del servidor.
- **Decisión:** `mensajes.ts` replica los textos de `CodigoError`, con una prueba.
- **Por qué:** si un texto cambia, la prueba falla.
- **Consecuencias y trade-offs:** dos copias de los textos.
- **Dónde se ve:** `frontend/src/app/core/mensajes.ts` y `backend/src/main/java/co/cordillera/transferencias/dominio/CodigoError.java`.

### D-14 Solo número enmascarado; sin titular ni números en el log
- **Tema:** seguridad
- **Contexto:** §6: número destino y titular son datos protegidos; §4.2: los registros no guardan números ni titulares.
- **Alternativas consideradas:** devolver el número completo; registrar el cuerpo de la petición.
- **Decisión:** respuestas con `XXXXXX` más 4 dígitos, sin titular, y log sin cuerpo.
- **Por qué:** lo que el servidor no envía ni registra no se expone.
- **Consecuencias y trade-offs:** la pantalla nunca muestra el número completo.
- **Dónde se ve:** `backend/src/main/java/co/cordillera/transferencias/dominio/Enmascarado.java` y `backend/src/test/java/co/cordillera/transferencias/PruebasPrivacidad.java`.

### D-15 Confiar en X-Cliente-Id y filtrar por cliente
- **Tema:** seguridad
- **Contexto:** §4.2: el gateway autentica y el servicio no recibe tokens.
- **Alternativas consideradas:** validar tokens en el servicio; ignorar la cabecera.
- **Decisión:** toda consulta filtra por el cliente de la cabecera; cuenta ajena es 404.
- **Por qué:** cumple §4.2.
- **Consecuencias y trade-offs:** depende de que el gateway sea la única entrada.
- **Dónde se ve:** `ServicioTransferencias.java` y `TransferenciaRepositorio.java`.

### D-16 Cliente: Angular standalone, signals y Reactive Forms
- **Tema:** stack
- **Contexto:** §6 exige Angular 17+ con TypeScript.
- **Alternativas consideradas:** Angular con NgModules; formularios por plantilla.
- **Decisión:** Angular 22 standalone, signals y Reactive Forms.
- **Por qué:** cumple §6 y deriva GMF y débito total del estado.
- **Consecuencias y trade-offs:** hay que usar signals con criterio.
- **Dónde se ve:** `frontend/src/app/features/transferencias/`.

### D-17 El interceptor no reintenta
- **Tema:** operación
- **Contexto:** línea 30: el interceptor reintentaba GET y POST con espera 0 ms.
- **Alternativas consideradas:** reintentar el POST con clave; reintentar solo GET.
- **Decisión:** el interceptor solo añade `X-Cliente-Id` e `Idempotency-Key`.
- **Por qué:** los reintentos son parte de los tres débitos (líneas 13 a 22).
- **Consecuencias y trade-offs:** el usuario reintenta a mano.
- **Dónde se ve:** `frontend/src/app/core/interceptor-cliente.ts`.

### D-18 Una Idempotency-Key por intento confirmado
- **Tema:** diseño
- **Contexto:** D-08 solo funciona si el reintento lleva la misma clave.
- **Alternativas consideradas:** clave nueva en cada POST; clave derivada de los datos.
- **Decisión:** se genera al confirmar y se reutiliza hasta que cambien los datos.
- **Por qué:** mismo intento, misma clave.
- **Consecuencias y trade-offs:** se pierde al recargar.
- **Dónde se ve:** `frontend/src/app/core/idempotencia.ts`.

### D-19 Borrador en sessionStorage sin cuenta destino
- **Tema:** seguridad
- **Contexto:** §2: abandonos tras recargar; §5.2: conservar lo escrito; §6: el destino no se guarda en el navegador.
- **Alternativas consideradas:** guardar todo el formulario; no guardar nada.
- **Decisión:** se guardan `monto`, `descripcion`, `idCuentaOrigen` y el paso; el destino queda vacío.
- **Por qué:** cumple §5.2 y §6.
- **Consecuencias y trade-offs:** el usuario vuelve a escribir el destino.
- **Dónde se ve:** `frontend/src/app/core/servicios/borrador-transferencia.ts`.

### D-20 Validar en el cliente solo lo verificable
- **Tema:** diseño
- **Contexto:** §5.2: validar en el cliente las reglas que pueda verificar.
- **Alternativas consideradas:** validar solo en el servidor; duplicar todas las reglas.
- **Decisión:** el cliente valida formato, rango, descripción, destino distinto del origen y monto contra saldo y cupo en pantalla.
- **Por qué:** el saldo y el tope reales solo los conoce el servidor.
- **Consecuencias y trade-offs:** el servidor puede rechazar si el saldo cambió.
- **Dónde se ve:** `frontend/src/app/core/validadores.ts`.

### D-21 Accesibilidad verificada con axe a 1280 y 360 px
- **Tema:** pruebas
- **Contexto:** §6: WCAG 2.2 AA desde 360 px; §7: revisión automática.
- **Alternativas consideradas:** axe solo en escritorio; solo revisión manual.
- **Decisión:** axe sobre la pantalla y la confirmación a los dos anchos.
- **Por qué:** es la verificación que pide §7.
- **Consecuencias y trade-offs:** axe no cubre todo WCAG.
- **Dónde se ve:** `frontend/e2e/transferencias.spec.ts`.

### D-22 Un solo comando de pruebas
- **Tema:** operación
- **Contexto:** §7: pruebas con un solo comando documentado en el README.
- **Alternativas consideradas:** tres comandos separados; un script que no detiene el servidor.
- **Decisión:** `pruebas.ps1` y `pruebas.sh` corren las tres suites y levantan y detienen el servidor.
- **Por qué:** un comando y sin procesos sobrantes.
- **Consecuencias y trade-offs:** necesita los puertos 8080 y 4200 libres.
- **Dónde se ve:** `pruebas.ps1`, `pruebas.sh` y `README.md`.

### D-23 Rendimiento con k6: 50 usuarios, 30 s y umbrales de §6
- **Tema:** rendimiento
- **Contexto:** §6: POST p95 ≤ 300 ms y GET p95 ≤ 200 ms; §7: medir el endpoint más exigido.
- **Alternativas consideradas:** medir solo el POST; iterar sin espera.
- **Decisión:** 50 usuarios virtuales, 30 s, un POST y un GET por iteración con 1 s de espera.
- **Por qué:** mide los dos endpoints con los umbrales de §6.
- **Consecuencias y trade-offs:** cada POST es de 1.000 pesos.
- **Dónde se ve:** `perf/transferencias.js` y `perf/RESULTADOS.md`.

### D-24 Pool de 50 conexiones y consultas del historial en paralelo
- **Tema:** rendimiento
- **Contexto:** §6: GET p95 ≤ 200 ms; con 10 conexiones dio 353 ms.
- **Alternativas consideradas:** subir solo el pool; quitar consultas.
- **Decisión:** pool de 50 y las tres consultas con `Mono.zip`.
- **Por qué:** medido: POST 129,53 ms y GET 124,34 ms.
- **Consecuencias y trade-offs:** más conexiones abiertas.
- **Dónde se ve:** `backend/src/main/resources/application.yml` y `ServicioTransferencias.java`.

### D-25 Datos iniciales generados por código
- **Tema:** datos
- **Contexto:** §4.1: cargar las cuentas y generar 60 históricas sin alterar saldos.
- **Alternativas consideradas:** script SQL con 60 filas; carga manual.
- **Decisión:** `SemillaDatos` las crea al arrancar, solo si no hay cuentas.
- **Por qué:** §4.1 pide generarlas por script.
- **Consecuencias y trade-offs:** el arranque escribe en la base.
- **Dónde se ve:** `backend/src/main/java/co/cordillera/transferencias/persistencia/SemillaDatos.java`.

### D-26 No se implementa el filtro por fechas
- **Tema:** proceso
- **Contexto:** §5.3 pide la guía, no el filtro; §1 no espera más endpoints ni pantallas.
- **Alternativas consideradas:** implementarlo además; solo describirlo.
- **Decisión:** solo la guía.
- **Por qué:** §5.3.
- **Consecuencias y trade-offs:** el filtro no existe.
- **Dónde se ve:** `GUIA-EXTENSION.md`.

### D-27 No se integra la consulta a listas restrictivas
- **Tema:** operación
- **Contexto:** §4.2 la lista como dependencia de producción sin contrato; en el incidente bloqueó el event loop.
- **Alternativas consideradas:** `RestTemplate` (repite el incidente); `WebClient` contra un servicio simulado.
- **Decisión:** no integrarla.
- **Por qué:** §4.2 no da su contrato.
- **Consecuencias y trade-offs:** el corte no consulta listas.
- **Dónde se ve:** `INCIDENTE.md`.

### D-28 Qué se probó y qué no
- **Tema:** pruebas
- **Contexto:** §7 pide indicarlo aquí.
- **Alternativas consideradas:** solo en el README; una sección nueva.
- **Decisión:** probado: servidor, 43 pruebas (cada regla y código de error, GMF, tope, atomicidad, 20 POST simultáneos, idempotencia, paginación, privacidad); cliente, 42 pruebas; e2e con axe, 12 pruebas; k6 (POST p95 129,53 ms, GET p95 124,34 ms). No probado: PostgreSQL 15 real (sin servidor disponible), Firefox (las pruebas corren en Chromium) y listas restrictivas (D-27).
- **Por qué:** lo pide §7.
- **Consecuencias y trade-offs:** hay que actualizar las cifras si cambian.
- **Dónde se ve:** `backend/src/test/`, `frontend/src/app/`, `frontend/e2e/` y `perf/RESULTADOS.md`.

## Lo que dejé fuera y por qué

- Filtro por rango de fechas (§5.3): se pide la guía (D-26).
- Consulta a listas restrictivas (§4.2): no hay contrato (D-27).
- Persistencia de RECHAZADAS (§4.2): S-03.
- PostgreSQL 15 real (§6): no hay servidor disponible (D-03).
- Firefox (§6): las pruebas corren en Chromium.

## Si tuviera más tiempo

- El filtro por rango de fechas de `GUIA-EXTENSION.md`.
- La suite contra PostgreSQL 15.
- Las pruebas en Firefox.
