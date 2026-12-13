import { screen, waitFor } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { setupStore } from '../app/store';
import { sessionStarted } from '../features/auth/authSlice';
import { ordersApi } from '../features/orders/api/ordersApi';
import { refreshSession } from '../shared/api/session';
import { emptyPage, fakeBackend, renderApp, session } from './utils';

describe('authentication', () => {
  it('registers without offering a role', async () => {
    const calls = fakeBackend(() => ({ status: 201, body: {} }));
    const { user, router } = renderApp('/register');

    await screen.findByLabelText('Nombre');
    expect(screen.queryByLabelText(/rol/i)).not.toBeInTheDocument();
    await user.type(screen.getByLabelText('Nombre'), 'Ana');
    await user.type(screen.getByLabelText('Email'), 'ana@test.local');
    await user.type(screen.getByLabelText('Contraseña'), 'password-123');
    await user.click(screen.getByRole('button', { name: 'Registrarme' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/login'));
    expect(calls[0].body).toEqual({ name: 'Ana', email: 'ana@test.local', password: 'password-123' });
  });

  it('redirects an admin to the back office after login and keeps the token in memory', async () => {
    fakeBackend((call) =>
      call.path === '/api/auth/login' ? { body: session('ADMIN', 'secret-token') } : { body: emptyPage },
    );
    const { user, router, store } = renderApp('/login');

    await user.type(await screen.findByLabelText('Email'), 'admin@test.local');
    await user.type(screen.getByLabelText('Contraseña'), 'password-123');
    await user.click(screen.getByRole('button', { name: 'Ingresar' }));

    await waitFor(() => expect(router.state.location.pathname).toBe('/admin/products'));
    expect(store.getState().auth.accessToken).toBe('secret-token');
    expect(JSON.stringify({ ...localStorage })).not.toContain('secret-token');
  });

  it('refreshes once for concurrent 401 responses and retries each request once', async () => {
    const calls = fakeBackend((call) => {
      if (call.path === '/api/auth/refresh') return { body: session('CUSTOMER', 'fresh') };
      return call.headers.get('Authorization') === 'Bearer fresh'
        ? { body: emptyPage }
        : { status: 401 };
    });
    const store = setupStore();
    store.dispatch(sessionStarted(session('CUSTOMER', 'stale')));

    const results = await Promise.all([
      store.dispatch(ordersApi.endpoints.getMyOrders.initiate(0)),
      store.dispatch(ordersApi.endpoints.getMyOrders.initiate(1)),
    ]);

    expect(results.map((r) => r.isSuccess)).toEqual([true, true]);
    expect(calls.filter((c) => c.path === '/api/auth/refresh')).toHaveLength(1);
    expect(calls.filter((c) => c.path === '/api/orders/me')).toHaveLength(4);
  });

  it('clears the session when the refresh fails', async () => {
    fakeBackend(() => ({ status: 401 }));
    const store = setupStore();
    store.dispatch(sessionStarted(session('CUSTOMER')));

    await expect(refreshSession(store.dispatch)).resolves.toBe(false);

    expect(store.getState().auth).toMatchObject({ status: 'anonymous', accessToken: null });
  });
});

describe('role routes', () => {
  it('sends anonymous visitors to login', async () => {
    fakeBackend(() => ({ body: emptyPage }));
    const { router } = renderApp('/orders');
    await waitFor(() => expect(router.state.location.pathname).toBe('/login'));
  });

  it('keeps customers out of administration', async () => {
    fakeBackend(() => ({ body: emptyPage }));
    const { router } = renderApp('/admin/inventory', 'CUSTOMER');

    await waitFor(() => expect(router.state.location.pathname).toBe('/products'));
    expect(screen.queryByRole('link', { name: 'Inventario' })).not.toBeInTheDocument();
  });

  it('keeps admins out of checkout', async () => {
    fakeBackend(() => ({ body: emptyPage }));
    const { router } = renderApp('/cart', 'ADMIN');

    await waitFor(() => expect(router.state.location.pathname).toBe('/admin/products'));
    expect(screen.queryByRole('link', { name: /Carrito/ })).not.toBeInTheDocument();
  });
});
