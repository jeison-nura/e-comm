import { createSlice, type PayloadAction } from '@reduxjs/toolkit';
import { MAX_QUANTITY } from '../../shared/config';

export interface CartItem {
  productId: string;
  name: string;
  /** Reference only; the backend prices the order. */
  price: number;
  quantity: number;
  /** Set when the catalog price changed after the item was added. */
  previousPrice?: number;
}

export interface CartState {
  ownerId: string | null;
  items: CartItem[];
  /** Idempotency key of the current checkout attempt. Any change to the cart discards it. */
  attemptKey: string | null;
}

const STORAGE_KEY = 'cart';
const empty: CartState = { ownerId: null, items: [], attemptKey: null };

export function loadCart(): CartState {
  try {
    const stored = JSON.parse(localStorage.getItem(STORAGE_KEY) ?? 'null') as CartState | null;
    return stored && Array.isArray(stored.items) ? stored : empty;
  } catch {
    return empty;
  }
}

export function saveCart(cart: CartState) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(cart));
  } catch {
    // Storage is a convenience; the cart still works in memory.
  }
}

const cartSlice = createSlice({
  name: 'cart',
  initialState: empty,
  reducers: {
    itemAdded(state, action: PayloadAction<Omit<CartItem, 'quantity'>>) {
      const item = state.items.find((i) => i.productId === action.payload.productId);
      if (item) item.quantity = Math.min(item.quantity + 1, MAX_QUANTITY);
      else state.items.push({ ...action.payload, quantity: 1 });
      state.attemptKey = null;
    },
    /** Display data only: the order payload is unchanged, so the checkout attempt stays. */
    itemRefreshed(state, action: PayloadAction<Omit<CartItem, 'quantity' | 'previousPrice'>>) {
      const item = state.items.find((i) => i.productId === action.payload.productId);
      if (!item) return;
      if (item.price !== action.payload.price) item.previousPrice = item.price;
      item.name = action.payload.name;
      item.price = action.payload.price;
    },
    quantityChanged(state, action: PayloadAction<{ productId: string; quantity: number }>) {
      const item = state.items.find((i) => i.productId === action.payload.productId);
      if (!item) return;
      item.quantity = Math.max(1, Math.min(action.payload.quantity, MAX_QUANTITY));
      state.attemptKey = null;
    },
    itemRemoved(state, action: PayloadAction<string>) {
      state.items = state.items.filter((i) => i.productId !== action.payload);
      state.attemptKey = null;
    },
    checkoutStarted(state, action: PayloadAction<string>) {
      state.attemptKey ??= action.payload;
    },
    checkoutAbandoned(state) {
      state.attemptKey = null;
    },
    /** A different user in the same browser must not inherit the cart. */
    cartOwnerChanged(state, action: PayloadAction<string>) {
      if (state.ownerId && state.ownerId !== action.payload) {
        state.items = [];
        state.attemptKey = null;
      }
      state.ownerId = action.payload;
    },
    cartCleared: () => empty,
  },
});

export const {
  itemAdded,
  itemRefreshed,
  quantityChanged,
  itemRemoved,
  checkoutStarted,
  checkoutAbandoned,
  cartOwnerChanged,
  cartCleared,
} = cartSlice.actions;
export const cartReducer = cartSlice.reducer;
