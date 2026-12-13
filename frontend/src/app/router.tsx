import type { ComponentType } from 'react';
import type { RouteObject } from 'react-router';
import { HomeRedirect, RequireRole } from '../features/auth/guards';
import { EmptyState, Spinner } from '../shared/components/ui';
import { Layout } from './Layout';

/** Each screen is downloaded the first time it is visited. */
const page = (load: () => Promise<ComponentType>) => ({ Component: load });

// A factory: React Router caches lazy loading per route object, so routers must not share them.
export const createRoutes = (): RouteObject[] => [
  {
    Component: Layout,
    HydrateFallback: Spinner,
    children: [
      { index: true, Component: HomeRedirect },
      { path: 'login', lazy: page(async () => (await import('../features/auth/pages/LoginPage')).LoginPage) },
      { path: 'register', lazy: page(async () => (await import('../features/auth/pages/RegisterPage')).RegisterPage) },
      { path: 'products', lazy: page(async () => (await import('../features/catalog/pages/ProductListPage')).ProductListPage) },
      { path: 'products/:id', lazy: page(async () => (await import('../features/catalog/pages/ProductDetailPage')).ProductDetailPage) },
      {
        element: <RequireRole role="CUSTOMER" />,
        children: [
          { path: 'cart', lazy: page(async () => (await import('../features/cart/pages/CartPage')).CartPage) },
          { path: 'orders', lazy: page(async () => (await import('../features/orders/pages/OrdersPage')).OrdersPage) },
        ],
      },
      {
        path: 'admin',
        element: <RequireRole role="ADMIN" />,
        children: [
          { path: 'products', lazy: page(async () => (await import('../features/catalog/pages/AdminProductsPage')).AdminProductsPage) },
          { path: 'products/new', lazy: page(async () => (await import('../features/catalog/pages/ProductFormPage')).ProductFormPage) },
          { path: 'products/:id/edit', lazy: page(async () => (await import('../features/catalog/pages/ProductFormPage')).ProductFormPage) },
          { path: 'inventory', lazy: page(async () => (await import('../features/inventory/pages/InventoryPage')).InventoryPage) },
        ],
      },
      { path: '*', element: <EmptyState message="La página no existe." /> },
    ],
  },
];
