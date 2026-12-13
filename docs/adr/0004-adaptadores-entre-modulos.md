# ADR 0004: los módulos se comunican a través de adaptadores de infraestructura

Fecha: 2026-12-12. Estado: aceptada por el responsable del proyecto.

## Contexto

`orders` e `inventory` usaban desde sus casos de uso los contratos y tipos de otros módulos. Si un
módulo pasara a ser un servicio aparte, habría que modificar esos casos de uso.

## Decisión

Cada módulo consumidor declara su propio puerto de salida y sus propios tipos en `application`. Un
adaptador en `infrastructure` lo implementa llamando al contrato público (`port.in`) del otro módulo
y traduce los datos y errores. ArchUnit prohíbe que `domain`, `application` y `presentation`
dependan de otro módulo.

| Consumidor | Puerto | Adaptador |
|---|---|---|
| `orders` | `ProductCatalogPort` | `CatalogProductsAdapter` |
| `orders` | `StockDeductionPort` | `InventoryStockAdapter` |
| `inventory` | `ProductLookupPort` | `CatalogLookupAdapter` |

## Consecuencias

- Migrar a microservicios cambia adaptadores (una llamada Java por un cliente HTTP), no casos de uso.
- Hay algo más de código: tipos propios y su conversión.
- Esto **no** basta para separar `inventory`: la orden y el descuento de stock comparten una
  transacción. Al separarlos haría falta una Saga (ver ADR 0001) y manejar fallos de red.
