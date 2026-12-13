import { api } from '../../shared/api/api';
import type { Session, User } from '../../shared/types';
import { cartCleared, cartOwnerChanged } from '../cart/cartSlice';
import { sessionEnded, sessionStarted } from './authSlice';

export const authApi = api.injectEndpoints({
  endpoints: (build) => ({
    register: build.mutation<User, { name: string; email: string; password: string }>({
      query: (body) => ({ url: '/auth/register', method: 'POST', body }),
    }),
    login: build.mutation<Session, { email: string; password: string }>({
      query: (body) => ({ url: '/auth/login', method: 'POST', body }),
      async onQueryStarted(_arg, { dispatch, queryFulfilled }) {
        try {
          const { data } = await queryFulfilled;
          dispatch(api.util.resetApiState());
          dispatch(cartOwnerChanged(data.user.id));
          dispatch(sessionStarted(data));
        } catch {
          // The form shows the error.
        }
      },
    }),
    logout: build.mutation<void, void>({
      query: () => ({ url: '/auth/logout', method: 'POST' }),
      async onQueryStarted(_arg, { dispatch, queryFulfilled }) {
        try {
          await queryFulfilled;
        } catch {
          // The local session is cleared even if the server cannot be reached.
        }
        dispatch(sessionEnded());
        dispatch(cartCleared());
        dispatch(api.util.resetApiState());
      },
    }),
  }),
});

export const { useRegisterMutation, useLoginMutation, useLogoutMutation } = authApi;
