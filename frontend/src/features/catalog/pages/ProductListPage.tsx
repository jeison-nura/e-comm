import { skipToken } from '@reduxjs/toolkit/query';
import { Link } from 'react-router';
import { EmptyState, ErrorAlert, Pagination, Spinner } from '../../../shared/components/ui';
import { PriceTag } from '../../../shared/components/PriceTag';
import { useGetAvailabilityQuery, useGetProductsQuery } from '../api/catalogApi';
import { AddToCartButton, AvailabilityBadge } from '../components/AddToCartButton';
import { ProductArt } from '../components/ProductArt';
import { ProductFiltersForm, useProductFilters } from '../components/ProductFiltersForm';
import { cn } from '../../../shared/components/styles';

export function ProductListPage() {
  const [filters, setFilter] = useProductFilters();
  const { data, error, isLoading } = useGetProductsQuery(filters);
  const ids = data?.content.map((p) => p.id) ?? [];
  const { data: availability } = useGetAvailabilityQuery(ids.length ? ids : skipToken, {
    refetchOnMountOrArgChange: true,
  });
  const stockById = new Map(availability?.map((a) => [a.productId, a]));

  return (
    <>
      <section className="mb-6 flex items-center justify-between gap-6 overflow-hidden rounded-3xl bg-brand-600 px-6 py-8 text-white sm:px-10">
        <div>
          <h1 className="text-3xl font-bold text-balance sm:text-5xl">Catálogo</h1>
          <p className="mt-3 max-w-md text-brand-100 sm:text-lg">
            Cosas útiles y bonitas para la casa, la cocina y el escritorio.
          </p>
        </div>
        <div aria-hidden="true" className="hidden gap-3 md:flex">
          {['cocina', 'oficina', 'hogar'].map((category, i) => (
            <ProductArt
              key={category}
              category={category}
              className={cn('size-28 rounded-3xl shadow-xl', ['-rotate-6', 'translate-y-4 rotate-3', '-rotate-2'][i])}
            />
          ))}
        </div>
      </section>
      <ProductFiltersForm filters={filters} onChange={setFilter} />
      <ErrorAlert error={error} />
      {isLoading && <Spinner />}
      {data && !data.content.length && <EmptyState message="No hay productos con esos filtros." />}
      <ul className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
        {data?.content.map((product) => (
          <li key={product.id} className="group flex flex-col overflow-hidden rounded-2xl border border-brand-100 bg-white transition-shadow hover:shadow-xl hover:shadow-brand-900/10">
            <div className="relative">
              <ProductArt category={product.category} className="aspect-4/3 w-full" />
              <span className="absolute top-3 right-3">
                <AvailabilityBadge available={stockById.get(product.id)?.available} />
              </span>
              <PriceTag price={product.price} className="absolute bottom-3 left-3" />
            </div>
            <div className="flex flex-1 flex-col gap-2 p-4">
              <p className="text-sm text-slate-500 capitalize">{product.category}</p>
              <Link to={`/products/${product.id}`} className="font-display text-lg leading-snug font-bold group-hover:text-brand-600">
                {product.name}
              </Link>
              <p className="line-clamp-2 text-sm text-slate-600">{product.description}</p>
              <div className="mt-auto pt-2 *:w-full">
                <AddToCartButton product={product} stock={stockById.get(product.id)?.quantity} />
              </div>
            </div>
          </li>
        ))}
      </ul>
      {data && <Pagination page={data.page} totalPages={data.totalPages} onChange={(p) => setFilter('page', String(p))} />}
    </>
  );
}
