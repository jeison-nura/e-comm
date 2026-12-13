import { Link } from 'react-router';
import { useAppDispatch, useAppSelector } from '../../../app/hooks';
import type { Product } from '../../../shared/types';
import { QuantityStepper } from '../../cart/components/QuantityStepper';
import { itemAdded, itemRemoved, quantityChanged } from '../../cart/cartSlice';
import { CartIcon } from '../../../shared/components/icons';
import { Button } from '../../../shared/components/ui';
import { buttonStyles, cn } from '../../../shared/components/styles';

export function AddToCartButton({ product, stock }: { product: Product; stock?: number }) {
  const role = useAppSelector((s) => s.auth.user?.role);
  const inCart = useAppSelector((s) => s.cart.items.find((i) => i.productId === product.id)?.quantity);
  const dispatch = useAppDispatch();

  if (role === 'ADMIN') {
    return (
      <Link className={buttonStyles('secondary')} to={`/admin/products/${product.id}/edit`}>
        Editar
      </Link>
    );
  }
  if (!role) {
    return (
      <Link className={buttonStyles('secondary')} to="/login">
        Ingresa para comprar
      </Link>
    );
  }
  if (inCart) {
    const change = (quantity: number) =>
      dispatch(
        quantity ? quantityChanged({ productId: product.id, quantity }) : itemRemoved(product.id),
      );
    // min 0: removing the last unit takes the product out of the cart.
    return <QuantityStepper name={product.name} quantity={inCart} stock={stock} min={0} onChange={change} />;
  }
  return (
    <Button
      disabled={!stock}
      onClick={() => dispatch(itemAdded({ productId: product.id, name: product.name, price: product.price }))}
    >
      <CartIcon />
      Agregar al carrito
    </Button>
  );
}

export function AvailabilityBadge({ available }: { available?: boolean }) {
  if (available === undefined) return null;
  return (
    <span
      className={cn(
        'rounded-full px-2.5 py-1 text-xs font-bold',
        available ? 'bg-green-100 text-green-800' : 'bg-slate-200 text-slate-600',
      )}
    >
      {available ? 'Disponible' : 'Agotado'}
    </span>
  );
}
