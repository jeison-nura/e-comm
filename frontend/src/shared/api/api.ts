import {
  createApi,
  fetchBaseQuery,
  type BaseQueryFn,
  type FetchArgs,
  type FetchBaseQueryError,
} from '@reduxjs/toolkit/query/react';
import { refreshSession } from './session';
import { API_URL } from '../config';

const rawBaseQuery = fetchBaseQuery({
  baseUrl: API_URL,
  credentials: 'include',
  prepareHeaders: (headers, { getState, arg }) => {
    const token = (getState() as { auth: { accessToken: string | null } }).auth.accessToken;
    const url = typeof arg === 'string' ? arg : arg.url;
    if (token && !url.startsWith('/auth/')) {
      headers.set('Authorization', `Bearer ${token}`);
    }
    return headers;
  },
});

/** On 401, refreshes once (shared between requests) and retries the original request once. */
const baseQueryWithReauth: BaseQueryFn<string | FetchArgs, unknown, FetchBaseQueryError> = async (
  args,
  api,
  extra,
) => {
  const url = typeof args === 'string' ? args : args.url;
  let result = await rawBaseQuery(args, api, extra);
  if (result.error?.status === 401 && !url.startsWith('/auth/')) {
    if (await refreshSession(api.dispatch)) {
      result = await rawBaseQuery(args, api, extra);
    } else {
      api.dispatch(apiSlice.util.resetApiState());
    }
  }
  return result;
};

const apiSlice = createApi({
  reducerPath: 'api',
  baseQuery: baseQueryWithReauth,
  tagTypes: ['Products', 'Availability', 'Inventory', 'Orders'],
  endpoints: () => ({}),
});

export const api = apiSlice;
