import { screen, waitFor } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { setupStore } from '../app/store';
import { cartOwnerChanged, checkoutStarted, itemAdded, itemRemoved, quantityChanged } from '../features/cart/cartSlice';
import { emptyPage, fakeBackend, renderApp, type Call } from './utils';

const mug = { productId: 'p1', name: 'Taza', price: 10.1 };
const order = { id: 'o1', status: 'CREATED', total: 20.2, createdAt: '2026-01-01T00:00:00Z', items: [] };
const catalogMug = { id: 'p1', name: 'Taza', price: 10.1, active: true };
/** The cart re-reads each product; only order requests get the given response. */
const checkoutBackend = (response: { status: number; body?: unknown }) =>
  fakeBackend((call) => {
    if (call.path === '/api/orders') return response;
    return { body: call.path === '/api/inventory/availability' ? inStock(100) : catalogMug };
  });
const inStock = (quantity: number) => [{ productId: 'p1', available: quantity > 0, quantity }];
const orderCalls = (calls: Call[]) => calls.filter((c) => c.method === 'POST' && c.path === '/api/orders');

function cartWithTwoMugs(path = '/cart') {
  const app = renderApp(path, 'CUSTOMER');
  app.store.dispatch(itemAdded(mug));
  app.store.dispatch(itemAdded(mug));
  return app;
}

describe('cart', () => {
  it('adds, clamps and removes items, and is not inherited by another user', () => {
    const store = setupStore();
    store.dispatch(cartOwnerChanged('a'));
    store.dispatch(itemAdded(mug));
    store.dispatch(quantityChanged({ productId: 'p1', quantity: 0 }));
    expect(store.getState().cart.items[0].quantity).toBe(1);

    store.dispatch(cartOwnerChanged('b'));
    expect(store.getState().cart.items).toEqual([]);

    store.dispatch(itemAdded(mug));
    store.dispatch(itemRemoved('p1'));
    expect(store.getState().cart.items).toEqual([]);
  });
});

describe('checkout', () => {
  it('sends only ids and quantities and clears the cart on success', async () => {
    const calls = checkoutBackend({ status: 201, body: order });
    const { user, store } = cartWithTwoMugs();

    await user.click(await screen.findByRole('button', { name: 'Confirmar compra' }));

    expect(await screen.findByText(/Orden creada/)).toBeInTheDocument();
    expect(orderCalls(calls)[0].body).toEqual({ items: [{ productId: 'p1', quantity: 2 }] });
    expect(orderCalls(calls)[0].headers.get('Idempotency-Key')).toMatch(/^[0-9a-f-]{36}$/);
    expect(store.getState().cart.items).toEqual([]);
  });

  it('reuses the key after an uncertain failure and changes it when the cart changes', async () => {
    const calls = checkoutBackend({ status: 500 });
    const { user } = cartWithTwoMugs();
    const confirm = async () => user.click(await screen.findByRole('button', { name: 'Confirmar compra' }));
    const keys = () => orderCalls(calls).map((c) => c.headers.get('Idempotency-Key'));

    await confirm();
    await screen.findByText(/No sabemos si la orden se creó/);
    await confirm();
    await waitFor(() => expect(keys()).toHaveLength(2));
    await user.click(screen.getByRole('button', { name: 'Agregar una unidad de Taza' }));
    await confirm();
    await waitFor(() => expect(keys()).toHaveLength(3));

    expect(keys()[1]).toBe(keys()[0]);
    expect(keys()[2]).not.toBe(keys()[0]);
  });

  it('explains a stock failure, keeps the cart and starts a new attempt', async () => {
    checkoutBackend({ status: 409, body: { code: 'INSUFFICIENT_STOCK', productId: 'p1' } });
    const { user, store } = cartWithTwoMugs();

    await user.click(await screen.findByRole('button', { name: 'Confirmar compra' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('No hay existencias suficientes: Taza');
    expect(store.getState().cart.items).toHaveLength(1);
    expect(store.getState().cart.attemptKey).toBeNull();
  });
});

describe('cart prices', () => {
  it('shows the current catalog price without discarding the checkout attempt', async () => {
    fakeBackend((call) => ({
      body: call.path === '/api/inventory/availability' ? inStock(100) : { ...catalogMug, price: 12 },
    }));
    const { store } = renderApp('/cart', 'CUSTOMER');
    store.dispatch(itemAdded(mug));
    store.dispatch(checkoutStarted('key-1'));

    expect(await screen.findByText(/El precio cambió/)).toBeInTheDocument();
    expect(store.getState().cart.items[0].price).toBe(12);
    expect(store.getState().cart.attemptKey).toBe('key-1');
  });
});

describe('screens', () => {
  const product = {
    id: 'p1', name: 'Taza', description: 'Cerámica', category: 'hogar', price: 10, active: true, version: 0,
  };

  it('sends catalog filters from the URL and shows availability', async () => {
    const queries: string[] = [];
    fakeBackend((call) => {
      if (call.path === '/api/inventory/availability') return { body: [{ productId: 'p1', available: false }] };
      queries.push(call.path);
      return { body: { ...emptyPage, content: [product], totalElements: 1, totalPages: 1 } };
    });
    renderApp('/products?category=hogar', 'CUSTOMER');

    expect(await screen.findByText('Agotado')).toBeInTheDocument();
    expect(await screen.findByRole('button', { name: 'hogar' })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByRole('button', { name: 'Agregar al carrito' })).toBeDisabled();
  });

  it('shows how many units are left on the product detail', async () => {
    fakeBackend((call) =>
      call.path === '/api/inventory/availability'
        ? { body: [{ productId: 'p1', available: true, quantity: 7 }] }
        : { body: product },
    );
    renderApp('/products/p1', 'CUSTOMER');

    expect(await screen.findByText('7 unidades disponibles')).toBeInTheDocument();
  });

  it('does not let the cart go beyond the units in stock', async () => {
    fakeBackend((call) =>
      call.path === '/api/inventory/availability'
        ? { body: inStock(2) }
        : { body: { ...emptyPage, content: [product], totalElements: 1, totalPages: 1 } },
    );
    const { user, store } = renderApp('/products', 'CUSTOMER');

    const add = await screen.findByRole('button', { name: 'Agregar al carrito' });
    await waitFor(() => expect(add).toBeEnabled());
    await user.click(add);
    const plus = screen.getByRole('button', { name: `Agregar una unidad de ${product.name}` });
    await user.click(plus);

    expect(plus).toBeDisabled();
    expect(store.getState().cart.items[0].quantity).toBe(2);
    const minus = screen.getByRole('button', { name: `Quitar una unidad de ${product.name}` });
    await user.click(minus);
    await user.click(minus);
    expect(store.getState().cart.items).toHaveLength(0);
  });

  it('restocks by sending an increment', async () => {
    const stock = { productId: 'p1', productName: 'Taza', active: true, availableQuantity: 3 };
    const calls = fakeBackend((call) => {
      if (call.path.endsWith('/movements')) return { body: [] };
      if (call.method === 'POST') return { body: stock };
      return { body: { ...emptyPage, content: [stock], totalPages: 1 } };
    });
    const { user } = renderApp('/admin/inventory', 'ADMIN');

    await user.click(await screen.findByRole('button', { name: 'Reponer' }));
    await user.type(screen.getByLabelText('Unidades a agregar'), '5');
    await user.click(screen.getByRole('button', { name: 'Agregar stock' }));

    await waitFor(() =>
      expect(calls.find((c) => c.method === 'POST')?.body).toEqual({ quantity: 5, note: '' }),
    );
  });

  it('validates the product form and creates a product', async () => {
    const calls = fakeBackend((call) =>
      call.method === 'POST' ? { status: 201, body: product } : { body: emptyPage },
    );
    const { user, router } = renderApp('/admin/products/new', 'ADMIN');

    await user.click(await screen.findByRole('button', { name: 'Guardar' }));
    expect(await screen.findByText('Ingresa el nombre')).toBeInTheDocument();

    await user.type(screen.getByLabelText('Nombre'), 'Taza');
    await user.type(screen.getByLabelText('Descripción'), 'Cerámica');
    await user.type(screen.getByLabelText('Categoría'), 'hogar');
    await user.type(screen.getByLabelText('Precio'), '10.5');
    await user.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/admin/products'));
    expect(calls.find((c) => c.method === 'POST')?.body).toEqual({
      name: 'Taza', description: 'Cerámica', category: 'hogar', price: 10.5,
    });
  });

  it('lists the order history', async () => {
    fakeBackend(() => ({
      body: {
        ...emptyPage,
        content: [
          {
            ...order,
            items: [{ productId: 'p1', productName: 'Taza', quantity: 2, unitPrice: 10.1, subtotal: 20.2 }],
          },
        ],
      },
    }));
    renderApp('/orders', 'CUSTOMER');

    expect(await screen.findByText(/2 × Taza/)).toBeInTheDocument();
  });
});
