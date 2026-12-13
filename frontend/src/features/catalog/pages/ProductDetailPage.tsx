import { Link, useParams } from 'react-router';
import { ErrorAlert, Spinner } from '../../../shared/components/ui';
import { PriceTag } from '../../../shared/components/PriceTag';
import { useGetAvailabilityQuery, useGetProductQuery } from '../api/catalogApi';
import { AddToCartButton, AvailabilityBadge } from '../components/AddToCartButton';
import { ProductArt } from '../components/ProductArt';

export function ProductDetailPage() {
  const id = useParams().id!; // The route only matches with an id.
  const { data: product, error, isLoading } = useGetProductQuery(id);
  const { data: availability } = useGetAvailabilityQuery([id], {
    refetchOnMountOrArgChange: true,
  });
  const available = availability?.[0]?.available;
  const quantity = availability?.[0]?.quantity;

  if (isLoading) return <Spinner />;
  if (!product) return <ErrorAlert error={error} />;

  return (
    <>
      <Link to="/products" className="mb-4 inline-block text-sm font-semibold text-brand-600 hover:underline">
        Volver al catálogo
      </Link>
      <article className="grid overflow-hidden rounded-3xl border border-brand-100 bg-white md:grid-cols-2">
        <ProductArt category={product.category} className="aspect-square max-h-[30rem] w-full" />
        <div className="flex flex-col items-start gap-4 p-6 md:p-10">
          <AvailabilityBadge available={available} />
          <h1 className="text-3xl font-bold sm:text-4xl">{product.name}</h1>
          <p className="text-sm text-slate-500 capitalize">{product.category}</p>
          <p className="max-w-prose whitespace-pre-line text-slate-700">{product.description}</p>
          <PriceTag price={product.price} className="text-2xl" />
          {quantity !== undefined && quantity > 0 && (
            <p className="font-semibold text-brand-700">
              {quantity === 1 ? '1 unidad disponible' : `${quantity} unidades disponibles`}
            </p>
          )}
          <AddToCartButton product={product} stock={quantity} />
        </div>
      </article>
    </>
  );
}
