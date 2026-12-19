# Guía: filtro por rango de fechas

Agregar `fechaDesde` y `fechaHasta` (AAAA-MM-DD, opcionales, inclusivas, en hora de Colombia) a `GET /api/v1/cuentas/{idCuenta}/transferencias` y a la pantalla. Si `fechaDesde` es posterior a `fechaHasta`, responde `400 VALIDACION`.

## Orden de trabajo

1. **Repositorio** (`backend/src/main/java/co/cordillera/transferencias/persistencia/TransferenciaRepositorio.java`): agrega el rango a la consulta de la lista y a la de `totalElementos`.
2. **Servicio** (`backend/src/main/java/co/cordillera/transferencias/dominio/ServicioTransferencias.java`): valida el rango y convierte las fechas de Colombia a UTC con `CalendarioColombia`.
3. **Controlador** (`backend/src/main/java/co/cordillera/transferencias/api/TransferenciaController.java`): recibe `fechaDesde` y `fechaHasta` como parámetros opcionales.
4. **Pruebas del servidor** (`backend/src/test/java/co/cordillera/transferencias/`): rango con resultados, solo un extremo, desde posterior a hasta, cuenta ajena en 404.
5. **Servicio del cliente** (`frontend/src/app/core/servicios/transferencias-api.ts`): envía las fechas solo si tienen valor.
6. **Pantalla** (`frontend/src/app/features/transferencias/transferencias.ts`): dos campos de fecha con etiqueta; al filtrar vuelve a la página 0.
7. **Pruebas del cliente y e2e** (`frontend/src/app/` y `frontend/e2e/transferencias.spec.ts`): parámetros enviados y filas filtradas, con axe.

## Errores comunes

- Comparar con UTC sin convertir desde Colombia.
- Dejar `fechaHasta` sin incluir el día completo.
- Filtrar la lista pero no `totalElementos`.
- No volver a la página 0 al filtrar.
- Enviar parámetros vacíos desde el cliente.
