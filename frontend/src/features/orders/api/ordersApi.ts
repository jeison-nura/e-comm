import { api } from '../../../shared/api/api';
import type { Order, OrderLine, Page } from '../../../shared/types';

export const ordersApi = api.injectEndpoints({
  endpoints: (build) => ({
    createOrder: build.mutation<Order, { idempotencyKey: string; items: OrderLine[] }>({
      query: ({ idempotencyKey, items }) => ({
        url: '/orders',
        method: 'POST',
        headers: { 'Idempotency-Key': idempotencyKey },
        body: { items },
      }),
      // Also after a stock error, so availability shown on screen is refreshed.
      invalidatesTags: ['Orders', 'Availability', 'Inventory', 'Products'],
    }),
    getMyOrders: build.query<Page<Order>, number>({
      query: (page) => ({ url: '/orders/me', params: { page } }),
      providesTags: ['Orders'],
    }),
  }),
});

export const { useCreateOrderMutation, useGetMyOrdersQuery } = ordersApi;
