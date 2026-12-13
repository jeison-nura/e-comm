import { useState } from 'react';
import { ReceiptIcon } from '../../../shared/components/icons';
import { EmptyState, ErrorAlert, Pagination, Spinner } from '../../../shared/components/ui';
import { formatDate, formatMoney } from '../../../shared/utils/format';
import { useGetMyOrdersQuery } from '../api/ordersApi';
import { cardStyles } from '../../../shared/components/styles';

export function OrdersPage() {
  const [page, setPage] = useState(0);
  const { data, error, isLoading } = useGetMyOrdersQuery(page, { refetchOnMountOrArgChange: true });

  return (
    <>
      <h1 className="mb-6 text-3xl font-bold">Mis órdenes</h1>
      <ErrorAlert error={error} />
      {isLoading && <Spinner />}
      {data && !data.content.length && <EmptyState message="Aún no tienes órdenes." />}
      <ul className="space-y-3">
        {data?.content.map((order) => (
          <li key={order.id} className={cardStyles}>
            <div className="flex flex-wrap justify-between gap-2">
              <div className="flex items-center gap-3">
                <span className="grid size-11 place-items-center rounded-xl bg-brand-50 text-brand-600">
                  <ReceiptIcon />
                </span>
                <div>
                  <p className="font-display font-bold" title={order.id}>
                    Orden {order.id.slice(0, 8)}
                  </p>
                  <p className="text-sm text-slate-500">{formatDate(order.createdAt)}</p>
                </div>
              </div>
              <p className="h-fit rounded-full bg-green-100 px-2.5 py-1 text-xs font-bold text-green-800">{order.status}</p>
            </div>
            <ul className="my-4 space-y-1 border-y border-brand-100 py-3 text-sm">
              {order.items.map((item) => (
                <li key={item.productId} className="flex justify-between gap-3">
                  <span>
                    {item.quantity} × {item.productName} ({formatMoney(item.unitPrice)})
                  </span>
                  <span>{formatMoney(item.subtotal)}</span>
                </li>
              ))}
            </ul>
            <p className="text-right font-display text-xl font-bold">Total: {formatMoney(order.total)}</p>
          </li>
        ))}
      </ul>
      {data && <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />}
    </>
  );
}
