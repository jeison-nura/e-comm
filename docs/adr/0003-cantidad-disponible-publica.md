# ADR 0003: la cantidad disponible es pública

Fecha: 2026-12-12. Estado: aceptada por el responsable del proyecto.

## Contexto

La matriz de autorización solo permitía al ADMIN ver cantidades de inventario. Se pidió mostrar
en el detalle del producto cuántas unidades quedan.

## Decisión

`GET /api/inventory/availability` devuelve `quantity` además de `available`, sin autenticación.
El listado de inventario y el historial de movimientos siguen siendo solo del ADMIN.

## Consecuencias

- Cualquiera puede conocer el stock de un producto y, consultándolo en el tiempo, estimar ventas.
- Alternativas descartadas: mostrarla solo cuando quedan pocas, o solo al ADMIN.
- La cantidad es informativa: quien garantiza que no se sobrevenda sigue siendo el descuento atómico.
