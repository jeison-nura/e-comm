import { api } from '../../../shared/api/api';
import type { Availability, Page, Product, ProductInput } from '../../../shared/types';

export interface ProductFilters {
  name?: string;
  category?: string;
  minPrice?: string;
  maxPrice?: string;
  sort?: string;
  page?: number;
  size?: number;
}

const params = (filters: ProductFilters) =>
  Object.fromEntries(Object.entries(filters).filter(([, v]) => v !== undefined && v !== ''));

export const catalogApi = api.injectEndpoints({
  endpoints: (build) => ({
    getProducts: build.query<Page<Product>, ProductFilters>({
      query: (filters) => ({ url: '/products', params: params(filters) }),
      providesTags: ['Products'],
    }),
    getProduct: build.query<Product, string>({
      query: (id) => `/products/${id}`,
      providesTags: ['Products'],
    }),
    getAdminProducts: build.query<Page<Product>, ProductFilters>({
      query: (filters) => ({ url: '/admin/products', params: params(filters) }),
      providesTags: ['Products'],
    }),
    getAdminProduct: build.query<Product, string>({
      query: (id) => `/admin/products/${id}`,
      providesTags: ['Products'],
    }),
    createProduct: build.mutation<Product, ProductInput>({
      query: (body) => ({ url: '/products', method: 'POST', body }),
      invalidatesTags: ['Products', 'Inventory'],
    }),
    updateProduct: build.mutation<Product, ProductInput & { id: string; active: boolean; version: number }>({
      query: ({ id, ...body }) => ({ url: `/products/${id}`, method: 'PUT', body }),
      // Also on failure, so a 409 reloads the current version.
      invalidatesTags: ['Products', 'Inventory'],
    }),
    deactivateProduct: build.mutation<void, string>({
      query: (id) => ({ url: `/products/${id}`, method: 'DELETE' }),
      invalidatesTags: ['Products', 'Inventory'],
    }),
    getAvailability: build.query<Availability[], string[]>({
      query: (ids) => ({ url: '/inventory/availability', params: { productIds: ids.join(',') } }),
      providesTags: ['Availability'],
    }),
  }),
});

export const {
  useGetProductsQuery,
  useGetProductQuery,
  useGetAdminProductsQuery,
  useGetAdminProductQuery,
  useCreateProductMutation,
  useUpdateProductMutation,
  useDeactivateProductMutation,
  useGetAvailabilityQuery,
} = catalogApi;
