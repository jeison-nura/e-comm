import { api } from '../../../shared/api/api';
import type { Page, StockLevel, StockMovement } from '../../../shared/types';

export const inventoryApi = api.injectEndpoints({
  endpoints: (build) => ({
    getInventory: build.query<Page<StockLevel>, number>({
      query: (page) => ({ url: '/admin/inventory', params: { page } }),
      providesTags: ['Inventory'],
    }),
    getMovements: build.query<StockMovement[], string>({
      query: (id) => `/admin/inventory/${id}/movements`,
      providesTags: ['Inventory'],
    }),
    restock: build.mutation<StockLevel, { productId: string; quantity: number; note?: string }>({
      query: ({ productId, ...body }) => ({
        url: `/admin/inventory/${productId}/restock`,
        method: 'POST',
        body,
      }),
      invalidatesTags: ['Inventory', 'Availability'],
    }),
  }),
});

export const { useGetInventoryQuery, useGetMovementsQuery, useRestockMutation } = inventoryApi;
