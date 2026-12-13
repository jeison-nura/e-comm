import { renderHook, act, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { setupStore } from '../app/store';
import {
  cartOwnerChanged,
  itemAdded,
  itemRefreshed,
  loadCart,
  quantityChanged,
  saveCart,
} from '../features/cart/cartSlice';
import { toApiError } from '../shared/api/errors';
import { refreshSession } from '../shared/api/session';
import { useDebounce } from '../shared/hooks/useDebounce';
import { fakeBackend, session } from './utils';

const mug = { productId: 'p1', name: 'Taza', price: 10 };

describe('api errors', () => {
  it('translates statuses, field errors and affected products', () => {
    expect(toApiError(undefined).status).toBe('NETWORK');
    expect(toApiError({ status: 'FETCH_ERROR' }).status).toBe('NETWORK');
    expect(toApiError({ status: 418 }).message).toBe('Ocurrió un error inesperado.');
    expect(toApiError({ status: 400, data: { errors: { name: 'requerido' } } }).message).toBe(
      'name: requerido',
    );
    expect(toApiError({ status: 409, data: { productId: 'p1' } }).productIds).toEqual(['p1']);
    expect(toApiError({ status: 409, data: { productIds: ['a', 'b'] } }).productIds).toEqual(['a', 'b']);
  });
});

describe('cart storage', () => {
  it('falls back to an empty cart when storage is missing, corrupt or unwritable', () => {
    expect(loadCart().items).toEqual([]);
    localStorage.setItem('cart', '{"items": "nope"}');
    expect(loadCart().items).toEqual([]);
    localStorage.setItem('cart', 'not json');
    expect(loadCart().items).toEqual([]);

    const write = vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new Error('quota');
    });
    expect(() => saveCart(loadCart())).not.toThrow();
    write.mockRestore();
  });

  it('increments repeated items and ignores changes to products it does not hold', () => {
    const store = setupStore();
    store.dispatch(cartOwnerChanged('a'));
    store.dispatch(cartOwnerChanged('a'));
    store.dispatch(itemAdded(mug));
    store.dispatch(itemAdded(mug));
    store.dispatch(quantityChanged({ productId: 'other', quantity: 5 }));
    store.dispatch(itemRefreshed({ ...mug, productId: 'other' }));
    store.dispatch(itemRefreshed({ ...mug, name: 'Taza grande' }));

    expect(store.getState().cart.items).toEqual([{ ...mug, name: 'Taza grande', quantity: 2 }]);
  });
});

describe('session refresh', () => {
  it('ends the session when the server cannot be reached', async () => {
    vi.stubGlobal('fetch', () => Promise.reject(new TypeError('offline')));
    const store = setupStore();

    await expect(refreshSession(store.dispatch)).resolves.toBe(false);
    expect(store.getState().auth.status).toBe('anonymous');
  });

  it('serializes refreshes across tabs with a Web Lock when the browser has one', async () => {
    fakeBackend(() => ({ body: session('CUSTOMER') }));
    const request = vi.fn((_name: string, run: () => Promise<boolean>) => run());
    vi.stubGlobal('navigator', { locks: { request } });

    await expect(refreshSession(setupStore().dispatch)).resolves.toBe(true);
    expect(request).toHaveBeenCalledWith('auth-refresh', expect.any(Function));
  });
});

describe('useDebounce', () => {
  it('publishes only the last value after the delay', () => {
    vi.useFakeTimers();
    const { result, rerender } = renderHook(({ value }) => useDebounce(value, 100), {
      initialProps: { value: 'a' },
    });
    rerender({ value: 'ab' });
    rerender({ value: 'abc' });
    expect(result.current).toBe('a');
    act(() => vi.advanceTimersByTime(100));
    expect(result.current).toBe('abc');
    vi.useRealTimers();
  });
});

describe('startup', () => {
  it('restores the session before showing any screen', async () => {
    fakeBackend((call) =>
      call.path === '/api/auth/refresh'
        ? { status: 401 }
        : { body: { content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 } },
    );
    document.body.innerHTML = '<div id="root"></div>';

    await act(async () => {
      await import('../main');
    });

    expect(await screen.findByText('Registrarse', {}, { timeout: 5000 })).toBeInTheDocument();
    document.body.innerHTML = '';
  });
});
