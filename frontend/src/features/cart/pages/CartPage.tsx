import { skipToken } from '@reduxjs/toolkit/query';
import { useState } from 'react';
import { Link } from 'react-router';
import { useAppSelector } from '../../../app/hooks';
import { toApiError, type ApiError } from '../../../shared/api/errors';
import { Alert, Button, EmptyState } from '../../../shared/components/ui';
import type { Order } from '../../../shared/types';
import { formatMoney } from '../../../shared/utils/format';
import { useGetAvailabilityQuery } from '../../catalog/api/catalogApi';
import { CartLine } from '../components/CartLine';
import { useCheckout } from '../useCheckout';
import { buttonStyles, cardStyles, cn } from '../../../shared/components/styles';

const BY_CODE: Record<string, (affected: string) => string> = {
  INSUFFICIENT_STOCK: (names) => `No hay existencias suficientes${names}. Ajusta la cantidad e intenta de nuevo.`,
  PRODUCT_NOT_PURCHASABLE: (names) => `Hay productos que ya no están disponibles${names}. Quítalos del carrito.`,
  IDEMPOTENCY_KEY_REUSED: () => 'Este intento de compra entró en conflicto. Revisa tus órdenes antes de volver a confirmar.',
};

function explain(error: ApiError, names: string[]): string {
  const byCode = BY_CODE[error.code ?? ''];
  if (byCode) return byCode(names.length ? `: ${names.join(', ')}` : '');
  const uncertain = error.status === 'NETWORK' || error.status >= 500;
  return uncertain ? 'No sabemos si la orden se creó. Puedes reintentar sin riesgo de duplicarla.' : error.message;
}

export function CartPage() {
  const items = useAppSelector((s) => s.cart.items);
  const { checkout, isLoading, error } = useCheckout();
  const [order, setOrder] = useState<Order | null>(null);
  const failure = error ? toApiError(error) : null;
  const ids = items.map((i) => i.productId);
  const { data: availability } = useGetAvailabilityQuery(ids.length ? ids : skipToken, {
    refetchOnMountOrArgChange: true,
  });
  const stockOf = (id: string) => availability?.find((a) => a.productId === id)?.quantity;
  const total = items.reduce((sum, i) => sum + Math.round(i.price * 100) * i.quantity, 0) / 100;

  if (order && !items.length) {
    return (
      <div className={cn(cardStyles, 'space-y-3')}>
        <Alert tone="success" message={`Orden creada por ${formatMoney(order.total)}.`} />
        <Link className={buttonStyles()} to="/orders">
          Ver mis órdenes
        </Link>
      </div>
    );
  }
  if (!items.length) {
    return (
      <EmptyState message="Tu carrito está vacío.">
        <Link className={buttonStyles()} to="/products">
          Ver el catálogo
        </Link>
      </EmptyState>
    );
  }

  return (
    <>
      <h1 className="mb-6 text-3xl font-bold">Carrito</h1>
      {failure && (
        <div className="mb-3">
          <Alert
            message={explain(
              failure,
              items.filter((i) => failure.productIds.includes(i.productId)).map((i) => i.name),
            )}
          />
        </div>
      )}
      <div className="grid items-start gap-6 lg:grid-cols-[1fr_20rem]">
      <ul className="space-y-3">
        {items.map((item) => (
          <CartLine key={item.productId} item={item} stock={stockOf(item.productId)} />
        ))}
      </ul>
      <aside className={cn(cardStyles, 'space-y-4 lg:sticky lg:top-24')}>
        <p className="font-display text-2xl font-bold">Total estimado: {formatMoney(total)}</p>
        <p className="text-sm text-slate-600">
          Al confirmar se crea la orden y las existencias se descuentan de inmediato. El precio final lo
          calcula el servidor. No se solicita ningún pago.
        </p>
        <Button
          className="w-full"
          disabled={isLoading}
          onClick={async () => setOrder(await checkout())}
        >
          {isLoading ? 'Confirmando…' : 'Confirmar compra'}
        </Button>
      </aside>
      </div>
    </>
  );
}
