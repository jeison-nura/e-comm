import { useEffect } from 'react';
import { useAppDispatch } from '../../../app/hooks';
import { TrashIcon } from '../../../shared/components/icons';
import { cardStyles, cn } from '../../../shared/components/styles';
import { Button } from '../../../shared/components/ui';
import { formatMoney } from '../../../shared/utils/format';
import { useGetProductQuery } from '../../catalog/api/catalogApi';
import { ProductArt } from '../../catalog/components/ProductArt';
import { itemRefreshed, itemRemoved, quantityChanged, type CartItem } from '../cartSlice';
import { QuantityStepper } from './QuantityStepper';

/** Re-reads the product when the cart opens, so the shown price is the current one. */
export function CartLine({ item, stock }: { item: CartItem; stock: number | undefined }) {
  const dispatch = useAppDispatch();
  const { currentData: product, error } = useGetProductQuery(item.productId, {
    refetchOnMountOrArgChange: true,
  });
  const gone = (error as { status?: unknown } | undefined)?.status === 404;
  const setQuantity = (quantity: number) =>
    dispatch(quantityChanged({ productId: item.productId, quantity }));

  useEffect(() => {
    if (product) {
      dispatch(itemRefreshed({ productId: product.id, name: product.name, price: product.price }));
    }
  }, [product, dispatch]);

  return (
    <li className={cn(cardStyles, 'flex flex-wrap items-center gap-3')}>
      <ProductArt category={product?.category} className="size-20 rounded-xl" />
      <div className="mr-auto">
        <p className="font-display text-lg font-bold">{item.name}</p>
        <p className="text-sm text-slate-500">{formatMoney(item.price)} c/u</p>
        {item.previousPrice !== undefined && (
          <p className="text-sm text-amber-700">El precio cambió: antes {formatMoney(item.previousPrice)}</p>
        )}
        {!gone && stock !== undefined && item.quantity > stock && (
          <p className="text-sm text-red-700">
            {stock === 0 ? 'Sin existencias. Elimínalo para continuar.' : `Solo quedan ${stock}. Reduce la cantidad.`}
          </p>
        )}
        {gone && <p className="text-sm text-red-700">Ya no está disponible. Elimínalo para continuar.</p>}
      </div>
      <QuantityStepper name={item.name} quantity={item.quantity} stock={stock} onChange={setQuantity} />
      <p className="w-28 text-right font-bold">{formatMoney((Math.round(item.price * 100) * item.quantity) / 100)}</p>
      <Button
        variant="secondary"
        aria-label={`Eliminar ${item.name}`}
        title="Eliminar"
        onClick={() => dispatch(itemRemoved(item.productId))}
      >
        <TrashIcon />
      </Button>
    </li>
  );
}
