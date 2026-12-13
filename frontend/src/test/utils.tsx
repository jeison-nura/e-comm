import { render } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Provider } from 'react-redux';
import { createMemoryRouter } from 'react-router';
import { RouterProvider } from 'react-router/dom';
import { vi } from 'vitest';
import { createRoutes } from '../app/router';
import { setupStore } from '../app/store';
import { sessionEnded, sessionStarted } from '../features/auth/authSlice';
import type { Role } from '../shared/types';

export interface Call {
  method: string;
  path: string;
  headers: Headers;
  body: unknown;
}

type Handler = (call: Call) => { status?: number; body?: unknown };

/** Replaces fetch with an in-memory backend and records every request. */
export function fakeBackend(handler: Handler) {
  const calls: Call[] = [];
  vi.stubGlobal('fetch', async (input: RequestInfo | URL, init?: RequestInit) => {
    const request = input instanceof Request ? input : new Request(input, init);
    const text = await request.clone().text();
    const url = new URL(request.url);
    const call = {
      method: request.method,
      path: url.pathname,
      headers: request.headers,
      body: text ? JSON.parse(text) : undefined,
    };
    calls.push(call);
    const { status = 200, body } = handler(call);
    return new Response(body === undefined ? null : JSON.stringify(body), {
      status,
      headers: { 'Content-Type': 'application/json' },
    });
  });
  return calls;
}

export const session = (role: Role, token = 'token') => ({
  accessToken: token,
  user: { id: `${role}-id`, name: role, email: `${role}@test.local`, role },
});

export const emptyPage = { content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 };

export function renderApp(path: string, role?: Role) {
  const store = setupStore();
  store.dispatch(role ? sessionStarted(session(role)) : sessionEnded());
  const router = createMemoryRouter(createRoutes(), { initialEntries: [path] });
  render(
    <Provider store={store}>
      <RouterProvider router={router} />
    </Provider>,
  );
  return { store, router, user: userEvent.setup() };
}
