# Incidente del 30 de noviembre

Líneas del registro de §4.1. Horas en UTC.

## Cronología

- 01 (16:55): 6 TPS, p95 185 ms, 1/8 hilos ocupados.
- 04-06 (17:00): 39 TPS, p95 1,9 s, 8/8 hilos, CPU 31 %; PostgreSQL y proveedor de listas sin cambios.
- 07-09 (17:01): 46 TPS, p95 7,8 s; listas restrictivas en hilos `reactor-http-nio`.
- 10-13 (17:01:52 a 17:02:05): el POST a81f recibe 504 a los 10 s; el cliente reintenta sin espera.
- 14-22 (17:02:05 a 17:02:28): el servicio termina a81f, a820 y a8c4 (TRF-90311, TRF-90377, TRF-90452, 850.000 cada una); el cliente solo ve el error de la línea 21.
- 23-24 (17:02:40 y 17:03:00): 74 TPS, p95 10,0 s, 1240 conexiones pendientes.
- 25-26 (17:05 y 17:08): el gateway pasa a 30 s y el p95 sube a 27,5 s.
- 27 (19:10): 7 TPS, p95 190 ms.
- 28-29 (01-dic 06:00): 1184 transferencias repetidas en 412 clientes el 30-nov, 203 el 15-nov, 0 el 31-oct.
- 30 (01-dic 08:00): el interceptor reintenta 2 veces GET y POST con espera 0 ms.

## Hipótesis descartadas

- Base de datos: 5/20 conexiones, 0 ms de bloqueos, p95 4 ms (línea 05).
- Proveedor de listas: p95 249 ms y 0 % de errores (línea 06).
- CPU: 31 a 37 % con 8/8 hilos ocupados (líneas 04, 07, 23).
- Solo el volumen: con 6 y 7 TPS todo va bien (líneas 01 y 27) y el 15-nov ya había 203 repetidas (línea 29).
- Ampliar el timeout del gateway: el p95 subió a 27,5 s (líneas 25 y 26).

## Causa raíz

Capa servidor: la consulta a listas restrictivas usa un cliente síncrono (RestTemplate) en los hilos del event loop (líneas 03, 08, 09). Con 2 réplicas × 4 hilos y 250 ms por llamada, la capacidad es unos 32 TPS; entran 39, 46 y 74 (líneas 04, 07, 23), así que se forma cola (línea 24).

Los débitos triples ocurren porque el gateway responde 504 sin cancelar (línea 12), el servicio termina igual (línea 15) y el cliente reintenta el POST sin espera y sin idempotencia (líneas 13, 17, 30).

## Acciones inmediatas

- Servidor: usar un cliente reactivo para listas restrictivas, o aislarlo en `Schedulers.boundedElastic()`.
- Cliente: quitar el reintento automático del POST.
- Operación: devolver el timeout del gateway a 10 s y reversar los débitos repetidos de la línea 28.

## Acciones permanentes

- Servidor: `Idempotency-Key` con restricción `UNIQUE` en la base.
- Cliente: reutilizar la misma clave cuando el usuario reintenta.
- Gateway: cancelar la solicitud al servicio cuando responde 504.

## Cómo verificar que no se repite

- Prueba de carga por encima de 45 TPS (2.700 por minuto, §4.1) con p95 dentro de los umbrales de §6.
- Prueba que repite un POST con la misma clave y comprueba un solo débito.
- Conciliación (§4.3) con cero transferencias repetidas.
