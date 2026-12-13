import { combineReducers, configureStore } from '@reduxjs/toolkit';
import { authReducer } from '../features/auth/authSlice';
import { cartReducer, loadCart, saveCart } from '../features/cart/cartSlice';
import { api } from '../shared/api/api';

const rootReducer = combineReducers({
  auth: authReducer,
  cart: cartReducer,
  [api.reducerPath]: api.reducer,
});

export type RootState = ReturnType<typeof rootReducer>;

export function setupStore() {
  const store = configureStore({
    reducer: rootReducer,
    preloadedState: { cart: loadCart() },
    middleware: (getDefault) => getDefault().concat(api.middleware),
  });
  // Only the cart is persisted. Tokens never leave memory.
  let previous = store.getState().cart;
  store.subscribe(() => {
    const { cart } = store.getState();
    if (cart !== previous) {
      previous = cart;
      saveCart(cart);
    }
  });
  return store;
}

export type AppStore = ReturnType<typeof setupStore>;
export type AppDispatch = AppStore['dispatch'];
