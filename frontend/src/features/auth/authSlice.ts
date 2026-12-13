import { createSlice, type PayloadAction } from '@reduxjs/toolkit';
import type { Session, User } from '../../shared/types';

export interface AuthState {
  status: 'checking' | 'authenticated' | 'anonymous';
  user: User | null;
  /** Memory only: never persisted. */
  accessToken: string | null;
}

const initialState: AuthState = { status: 'checking', user: null, accessToken: null };

const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    sessionStarted: (_state, action: PayloadAction<Session>) => ({
      status: 'authenticated',
      user: action.payload.user,
      accessToken: action.payload.accessToken,
    }),
    sessionEnded: () => ({ status: 'anonymous' as const, user: null, accessToken: null }),
  },
});

export const { sessionStarted, sessionEnded } = authSlice.actions;
export const authReducer = authSlice.reducer;
