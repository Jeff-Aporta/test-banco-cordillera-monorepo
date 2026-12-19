# Riesgos

- **R-01** H2 no es PostgreSQL 15 (§4.2). Probabilidad alta, impacto alto. Mitigación: SQL portable y H2 en modo PostgreSQL. Verificación: correr las pruebas contra PostgreSQL 15.
- **R-02** Transferencias simultáneas desde la misma cuenta (§6). Probabilidad alta, impacto alto. Mitigación: bloqueo en orden de id y débito condicional. Verificación: `PruebasConcurrencia`.
- **R-03** Saldo desincronizado si débito y abono no son atómicos (§5.1). Probabilidad baja, impacto muy alto. Mitigación: una sola transacción. Verificación: `PruebasAtomicidad`.
- **R-04** Tope diario con el día mal delimitado entre UTC y Colombia (§4.3, §6). Probabilidad media, impacto alto. Mitigación: día de Colombia convertido a intervalo UTC. Verificación: `PruebasTopeDiario`.
- **R-05** Reintento del POST duplica el débito (§2, línea 30). Probabilidad media, impacto muy alto. Mitigación: `Idempotency-Key` única y sin reintentos automáticos. Verificación: `PruebasIdempotencia`.
- **R-06** Consulta a listas restrictivas bloqueante en el event loop (§4.2, líneas 03, 08, 09). Probabilidad alta, impacto alto. Mitigación: cliente reactivo o `boundedElastic`. Verificación: carga por encima de 45 TPS.
- **R-07** Pico de quincena de 2.700 por minuto (§4.1). Probabilidad alta, impacto alto. Mitigación: pool de 50 conexiones. Verificación: k6 con los umbrales de §6 (`perf/RESULTADOS.md`).
- **R-08** Número destino o titular en logs, URL o navegador (§4.2, §6). Probabilidad media, impacto alto. Mitigación: respuestas y logs enmascarados y borrador sin destino. Verificación: `PruebasPrivacidad` y la e2e.
- **R-09** `X-Cliente-Id` falsificable si se salta el gateway (§4.2). Probabilidad media, impacto alto. Mitigación: toda consulta filtra por cliente. Verificación: una cuenta ajena da 404.
- **R-10** Mensajes distintos entre cliente y servidor (§5.2). Probabilidad media, impacto bajo. Mitigación: `mensajes.ts` replica los textos del servidor. Verificación: prueba que fija los literales.
- **R-11** Incumplimiento de WCAG 2.2 AA desde 360 px (§6). Probabilidad media, impacto medio. Mitigación: revisión con axe. Verificación: `npm run e2e`.
