# ADR 0001: Sin Saga en la creación de órdenes

**Estado:** aceptada.

## Contexto
`orders` e `inventory` son bounded contexts separados, pero comparten una base PostgreSQL.

## Decisión
La orden, el descuento de stock, los movimientos y el registro de idempotencia se confirman en una
única transacción ACID. No hay eventos, estados intermedios ni compensaciones.

## Consecuencias
La atomicidad la garantiza la base de datos. Si aparece un proveedor de pagos externo o se separan
servicios, habrá que introducir reservas temporales de stock y una Saga, porque una llamada de red
no puede formar parte de la transacción.
