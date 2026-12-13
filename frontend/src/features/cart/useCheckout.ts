import { useStore } from 'react-redux';
import { useAppDispatch } from '../../app/hooks';
import type { RootState } from '../../app/store';
import { toApiError } from '../../shared/api/errors';
import { useCreateOrderMutation } from '../orders/api/ordersApi';
import { cartCleared, checkoutAbandoned, checkoutStarted } from './cartSlice';

export function useCheckout() {
  const dispatch = useAppDispatch();
  const store = useStore<RootState>();
  const [createOrder, state] = useCreateOrderMutation();

  async function checkout() {
    // One key per logical attempt: an uncertain retry reuses it with the same payload.
    dispatch(checkoutStarted(crypto.randomUUID()));
    const { items, attemptKey } = store.getState().cart;
    const result = await createOrder({
      idempotencyKey: attemptKey!,
      items: items.map(({ productId, quantity }) => ({ productId, quantity })),
    });
    if (!result.error) {
      dispatch(cartCleared());
      return result.data;
    }
    const { status } = toApiError(result.error);
    // A definitive rejection ends the attempt. Network and server errors keep the key.
    if (typeof status === 'number' && status < 500 && status !== 401) {
      dispatch(checkoutAbandoned());
    }
    return null;
  }

  return { checkout, ...state };
}
