import { useState } from 'react';
import { EmptyState, ErrorAlert, Pagination, Spinner } from '../../../shared/components/ui';
import { useGetInventoryQuery } from '../api/inventoryApi';
import { StockRow } from '../components/StockRow';

export function InventoryPage() {
  const [page, setPage] = useState(0);
  const { data, error, isLoading } = useGetInventoryQuery(page);

  return (
    <>
      <h1 className="mb-6 text-3xl font-bold">Inventario</h1>
      <ErrorAlert error={error} />
      {isLoading && <Spinner />}
      {data && !data.content.length && <EmptyState message="Crea un producto para gestionar su stock." />}
      <ul className="space-y-2">
        {data?.content.map((stock) => <StockRow key={stock.productId} stock={stock} />)}
      </ul>
      {data && <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />}
    </>
  );
}
