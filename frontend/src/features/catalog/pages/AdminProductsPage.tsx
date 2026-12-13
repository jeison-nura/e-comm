import { useState } from 'react';
import { Link } from 'react-router';
import { Button, EmptyState, ErrorAlert, Pagination, Spinner } from '../../../shared/components/ui';
import { formatMoney } from '../../../shared/utils/format';
import { useDeactivateProductMutation, useGetAdminProductsQuery } from '../api/catalogApi';
import { ProductArt } from '../components/ProductArt';
import { ProductFiltersForm, useProductFilters } from '../components/ProductFiltersForm';
import { buttonStyles, cardStyles, cn } from '../../../shared/components/styles';

function DeactivateButton(props: {
  confirming: boolean;
  busy: boolean;
  onAsk: () => void;
  onCancel: () => void;
  onConfirm: () => void;
}) {
  if (!props.confirming) {
    return (
      <Button variant="secondary" onClick={props.onAsk}>
        Desactivar
      </Button>
    );
  }
  return (
    <>
      <Button disabled={props.busy} onClick={props.onConfirm}>
        Confirmar desactivación
      </Button>
      <Button variant="secondary" onClick={props.onCancel}>
        Cancelar
      </Button>
    </>
  );
}

export function AdminProductsPage() {
  const [filters, setFilter] = useProductFilters();
  const { data, error, isLoading } = useGetAdminProductsQuery(filters);
  const [deactivate, deactivation] = useDeactivateProductMutation();
  const [confirming, setConfirming] = useState<string | null>(null);

  return (
    <>
      <div className="mb-4 flex items-center justify-between gap-3">
        <h1 className="text-3xl font-bold">Productos</h1>
        <Link to="/admin/products/new" className={buttonStyles()}>
          Nuevo producto
        </Link>
      </div>
      <ProductFiltersForm filters={filters} onChange={setFilter} />
      <ErrorAlert error={error ?? deactivation.error} />
      {isLoading && <Spinner />}
      {data && !data.content.length && <EmptyState message="No hay productos." />}
      <ul className="space-y-2">
        {data?.content.map((product) => (
          <li key={product.id} className={cn(cardStyles, 'flex flex-wrap items-center gap-3')}>
            <ProductArt category={product.category} className="size-14 rounded-xl" />
            <div className="mr-auto">
              <p className="font-medium">
                {product.name}
                {!product.active && <span className="ml-2 text-xs text-red-700">(inactivo)</span>}
              </p>
              <p className="text-sm text-slate-500">
                {product.category} · {formatMoney(product.price)}
              </p>
            </div>
            <Link to={`/admin/products/${product.id}/edit`} className={buttonStyles('secondary')}>
              Editar
            </Link>
            {product.active && (
              <DeactivateButton
                confirming={confirming === product.id}
                busy={deactivation.isLoading}
                onAsk={() => setConfirming(product.id)}
                onCancel={() => setConfirming(null)}
                onConfirm={async () => {
                  await deactivate(product.id);
                  setConfirming(null);
                }}
              />
            )}
          </li>
        ))}
      </ul>
      {data && <Pagination page={data.page} totalPages={data.totalPages} onChange={(p) => setFilter('page', String(p))} />}
    </>
  );
}
