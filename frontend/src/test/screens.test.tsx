import { screen, waitFor, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { itemAdded } from '../features/cart/cartSlice';
import { emptyPage, fakeBackend, renderApp, type Call } from './utils';

const mug = {
  id: 'p1',
  name: 'Taza',
  description: 'Cerámica',
  category: 'hogar',
  price: 10,
  active: true,
  version: 3,
};
const retired = { ...mug, id: 'p2', name: 'Silla', active: false };
const pageOf = (...content: unknown[]) => ({ ...emptyPage, content, totalElements: content.length, totalPages: 2 });
const stock = (quantity: number) => [{ productId: 'p1', available: quantity > 0, quantity }];
const item = { productId: 'p1', name: 'Taza', price: 10 };
const calledWith = (calls: Call[], method: string, path: string) =>
  calls.filter((c) => c.method === method && c.path === path);

describe('navigation and access', () => {
  it('sends each role home and logs out', async () => {
    const calls = fakeBackend(() => ({ body: pageOf() }));
    const { router, user, store } = renderApp('/', 'ADMIN');

    await waitFor(() => expect(router.state.location.pathname).toBe('/admin/products'));
    await user.click(screen.getByRole('button', { name: /Salir/ }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/login'));
    expect(calledWith(calls, 'POST', '/api/auth/logout')).toHaveLength(1);
    expect(store.getState().auth.status).toBe('anonymous');
  });

  it('clears the local session even if logout fails', async () => {
    fakeBackend((call) => (call.path === '/api/auth/logout' ? { status: 500 } : { body: pageOf() }));
    const { user, store } = renderApp('/products', 'CUSTOMER');

    await user.click(await screen.findByRole('button', { name: /Salir/ }));
    await waitFor(() => expect(store.getState().auth.status).toBe('anonymous'));
  });

  it('shows a not-found page', async () => {
    fakeBackend(() => ({ body: pageOf() }));
    renderApp('/nothing-here');
    expect(await screen.findByText('La página no existe.')).toBeInTheDocument();
  });
});

describe('account forms', () => {
  it.each([
    [401, 'Email o contraseña incorrectos.'],
    [429, 'Demasiados intentos. Espera un momento y vuelve a probar.'],
  ])('explains a failed login (%i)', async (status, message) => {
    fakeBackend(() => ({ status }));
    const { user } = renderApp('/login');

    await user.click(await screen.findByRole('button', { name: 'Ingresar' }));
    expect(await screen.findByText('Ingresa un email válido')).toBeInTheDocument();
    await user.type(screen.getByLabelText('Email'), 'a@test.local');
    await user.type(screen.getByLabelText('Contraseña'), 'password-123');
    await user.click(screen.getByRole('button', { name: 'Ingresar' }));

    expect(await screen.findByText(message)).toBeInTheDocument();
  });

  it.each([
    [409, 'Ese email ya está registrado.'],
    [500, 'Ocurrió un error inesperado.'],
  ])('validates and explains a failed registration (%i)', async (status, message) => {
    fakeBackend(() => ({ status }));
    const { user } = renderApp('/register');

    await user.click(await screen.findByRole('button', { name: 'Registrarme' }));
    expect(await screen.findByText('Ingresa tu nombre')).toBeInTheDocument();
    expect(screen.getByText('Mínimo 8 caracteres')).toBeInTheDocument();
    await user.type(screen.getByLabelText('Nombre'), 'Ana');
    await user.type(screen.getByLabelText('Email'), 'a@test.local');
    await user.type(screen.getByLabelText('Contraseña'), 'password-123');
    await user.click(screen.getByRole('button', { name: 'Registrarme' }));

    expect(await screen.findByText(message)).toBeInTheDocument();
  });

  it('confirms the account after registering', async () => {
    fakeBackend(() => ({ status: 201, body: {} }));
    const { user } = renderApp('/register');

    await user.type(await screen.findByLabelText('Nombre'), 'Ana');
    await user.type(screen.getByLabelText('Email'), 'a@test.local');
    await user.type(screen.getByLabelText('Contraseña'), 'password-123');
    await user.click(screen.getByRole('button', { name: 'Registrarme' }));

    expect(await screen.findByText('Cuenta creada. Ya puedes ingresar.')).toBeInTheDocument();
  });
});

describe('catalog screens', () => {
  const catalog = (call: Call) =>
    call.path === '/api/inventory/availability' ? { body: stock(4) } : { body: pageOf(mug) };

  it('filters by name, price, order, category and page', async () => {
    const calls = fakeBackend(catalog);
    const { user, router } = renderApp('/products', 'CUSTOMER');
    const search = () => router.state.location.search;

    await user.type(await screen.findByLabelText('Nombre'), 'taz');
    await waitFor(() => expect(search()).toContain('name=taz'));
    await user.type(screen.getByLabelText('Precio mínimo'), '1');
    await user.type(screen.getByLabelText('Precio máximo'), '9');
    await user.selectOptions(screen.getByLabelText('Orden'), 'price,desc');
    await user.click(await screen.findByRole('button', { name: 'hogar' }));
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));
    expect(search()).toContain('page=1');
    await user.click(screen.getByRole('button', { name: 'Todo' }));

    expect(search()).toContain('minPrice=1');
    expect(search()).toContain('maxPrice=9');
    expect(search()).not.toContain('category');
    expect(search()).not.toContain('page');
    expect(calls.length).toBeGreaterThan(3);
  });

  it('says when nothing matches', async () => {
    fakeBackend(() => ({ body: emptyPage }));
    renderApp('/products?page=abc');
    expect(await screen.findByText('No hay productos con esos filtros.')).toBeInTheDocument();
  });

  it.each([
    ['CUSTOMER', 'button', 'Agregar al carrito'],
    ['ADMIN', 'link', 'Editar'],
    [undefined, 'link', 'Ingresa para comprar'],
  ] as const)('offers the right action on the detail page to %s', async (role, kind, name) => {
    fakeBackend((call) =>
      call.path === '/api/inventory/availability' ? { body: stock(1) } : { body: mug },
    );
    renderApp('/products/p1', role);

    expect(await screen.findByRole(kind, { name })).toBeInTheDocument();
    expect(await screen.findByText('1 unidad disponible')).toBeInTheDocument();
  });

  it('shows a sold-out product without units', async () => {
    fakeBackend((call) =>
      call.path === '/api/inventory/availability' ? { body: stock(0) } : { body: mug },
    );
    renderApp('/products/p1', 'CUSTOMER');

    expect(await screen.findByText('Agotado')).toBeInTheDocument();
    expect(screen.queryByText(/disponibles?$/)).not.toBeInTheDocument();
  });

  it('reports a product that does not exist', async () => {
    fakeBackend(() => ({ status: 404 }));
    renderApp('/products/missing');
    expect(await screen.findByRole('alert')).toHaveTextContent('No encontramos lo que buscas.');
  });
});

describe('cart lines', () => {
  const cartBackend = (units: number, product: { status?: number; body?: unknown } = { body: mug }) =>
    fakeBackend((call) =>
      call.path === '/api/inventory/availability' ? { body: stock(units) } : product,
    );

  it('warns when stock fell below the cart and lets the customer fix or remove the line', async () => {
    cartBackend(1);
    const { user, store } = renderApp('/cart', 'CUSTOMER');
    store.dispatch(itemAdded(item));
    store.dispatch(itemAdded(item));
    store.dispatch(itemAdded(item));

    expect(await screen.findByText('Solo quedan 1. Reduce la cantidad.')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Quitar una unidad de Taza' }));
    expect(store.getState().cart.items[0].quantity).toBe(2);
    await user.click(screen.getByRole('button', { name: 'Eliminar Taza' }));
    expect(await screen.findByText('Tu carrito está vacío.')).toBeInTheDocument();
  });

  it('flags products that sold out or were withdrawn', async () => {
    cartBackend(0);
    const soldOut = renderApp('/cart', 'CUSTOMER');
    soldOut.store.dispatch(itemAdded(item));
    expect(await screen.findByText('Sin existencias. Elimínalo para continuar.')).toBeInTheDocument();
  });

  it('flags a product that is no longer published', async () => {
    cartBackend(5, { status: 404 });
    const { store } = renderApp('/cart', 'CUSTOMER');
    store.dispatch(itemAdded(item));
    expect(await screen.findByText(/Ya no está disponible/)).toBeInTheDocument();
  });
});

describe('product administration', () => {
  const admin = (call: Call) => {
    if (call.method === 'DELETE') return { status: 204 };
    if (call.path === '/api/admin/products/p1') return { body: mug };
    return { body: pageOf(mug, retired) };
  };

  it('deactivates only after confirmation', async () => {
    const calls = fakeBackend(admin);
    const { user, router } = renderApp('/admin/products', 'ADMIN');

    await user.click(await screen.findByRole('button', { name: 'Desactivar' }));
    await user.click(screen.getByRole('button', { name: 'Cancelar' }));
    expect(calledWith(calls, 'DELETE', '/api/products/p1')).toHaveLength(0);
    await user.click(screen.getByRole('button', { name: 'Desactivar' }));
    await user.click(screen.getByRole('button', { name: 'Confirmar desactivación' }));

    await waitFor(() => expect(calledWith(calls, 'DELETE', '/api/products/p1')).toHaveLength(1));
    expect(screen.getByText('(inactivo)')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));
    expect(router.state.location.search).toContain('page=1');
  });

  it('says when there are no products', async () => {
    fakeBackend(() => ({ body: emptyPage }));
    renderApp('/admin/products', 'ADMIN');
    expect(await screen.findByText('No hay productos.')).toBeInTheDocument();
  });

  it('edits with the current version and explains a concurrent change', async () => {
    const calls = fakeBackend((call) => (call.method === 'PUT' ? { status: 409 } : admin(call)));
    const { user } = renderApp('/admin/products/p1/edit', 'ADMIN');

    const name = await screen.findByLabelText('Nombre');
    await waitFor(() => expect(name).toHaveValue('Taza'));
    await user.click(screen.getByLabelText('Activo'));
    await user.click(screen.getByRole('button', { name: 'Guardar' }));

    expect(await screen.findByText(/Otra persona modificó este producto/)).toBeInTheDocument();
    expect(calledWith(calls, 'PUT', '/api/products/p1')[0].body).toMatchObject({ version: 3, active: false });
  });

  it('returns to the list after saving', async () => {
    fakeBackend((call) => (call.method === 'PUT' ? { body: mug } : admin(call)));
    const { user, router } = renderApp('/admin/products/p1/edit', 'ADMIN');

    const name = await screen.findByLabelText('Nombre');
    await waitFor(() => expect(name).toHaveValue('Taza'));
    await user.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/admin/products'));
  });

  it('shows why a new product was rejected and why one cannot be loaded', async () => {
    fakeBackend((call) => (call.method === 'POST' ? { status: 400 } : { status: 404 }));
    const { user, router } = renderApp('/admin/products/new', 'ADMIN');

    await user.click(await screen.findByRole('button', { name: 'Guardar' }));
    expect(await screen.findByText('Ingresa la categoría')).toBeInTheDocument();
    expect(screen.getByText('Ingresa la descripción')).toBeInTheDocument();
    await user.type(screen.getByLabelText('Nombre'), 'Taza');
    await user.type(screen.getByLabelText('Descripción'), 'Cerámica');
    await user.type(screen.getByLabelText('Categoría'), 'hogar');
    await user.type(screen.getByLabelText('Precio'), '1');
    await user.click(screen.getByRole('button', { name: 'Guardar' }));
    expect(await screen.findByText('Revisa los datos ingresados.')).toBeInTheDocument();

    await router.navigate('/admin/products/missing/edit');
    expect(await screen.findByText('No encontramos lo que buscas.')).toBeInTheDocument();
  });
});

describe('inventory and order screens', () => {
  const level = (availableQuantity: number, productId: string, active = true) => ({
    productId,
    productName: `Producto ${productId}`,
    active,
    availableQuantity,
  });

  it('shows stock levels and the movement history, and keeps a rejected restock', async () => {
    fakeBackend((call) => {
      if (call.path.endsWith('/movements')) {
        return {
          body: [
            { id: 'm1', quantityDelta: 5, type: 'RESTOCK', note: 'Proveedor', createdAt: '2026-01-01T00:00:00Z' },
            { id: 'm2', quantityDelta: -2, type: 'ORDER_DEDUCTION', note: null, createdAt: '2026-01-02T00:00:00Z' },
          ],
        };
      }
      if (call.method === 'POST') return { status: 400 };
      return { body: pageOf(level(0, 'a', false), level(3, 'b'), level(30, 'c')) };
    });
    const { user } = renderApp('/admin/inventory', 'ADMIN');

    const row = (await screen.findByText('Producto b')).closest('li')!;
    await user.click(within(row).getByRole('button', { name: 'Reponer' }));
    expect(await within(row).findByText(/Reposición · \+5 · Proveedor/)).toBeInTheDocument();
    expect(within(row).getByText(/Venta · -2/)).toBeInTheDocument();

    await user.click(within(row).getByRole('button', { name: 'Agregar stock' }));
    expect(await within(row).findByText('Ingresa una cantidad')).toBeInTheDocument();
    await user.type(within(row).getByLabelText('Unidades a agregar'), '4');
    await user.click(within(row).getByRole('button', { name: 'Agregar stock' }));
    expect(await within(row).findByText('Revisa los datos ingresados.')).toBeInTheDocument();
    expect(within(row).getByLabelText('Unidades a agregar')).toHaveValue(4);

    await user.click(within(row).getByRole('button', { name: 'Cerrar' }));
    expect(within(row).queryByLabelText('Unidades a agregar')).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Siguiente' }));
  });

  it('invites to create a product when there is no inventory', async () => {
    fakeBackend(() => ({ body: emptyPage }));
    renderApp('/admin/inventory', 'ADMIN');
    expect(await screen.findByText('Crea un producto para gestionar su stock.')).toBeInTheDocument();
  });

  it('says when there are no orders yet', async () => {
    fakeBackend(() => ({ body: emptyPage }));
    renderApp('/orders', 'CUSTOMER');
    expect(await screen.findByText('Aún no tienes órdenes.')).toBeInTheDocument();
  });
});
