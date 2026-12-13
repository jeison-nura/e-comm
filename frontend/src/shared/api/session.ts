import type { Dispatch } from '@reduxjs/toolkit';
import { sessionEnded, sessionStarted } from '../../features/auth/authSlice';
import type { Session } from '../types';
import { API_URL } from '../config';

let inFlight: Promise<boolean> | null = null;

async function requestRefresh(dispatch: Dispatch): Promise<boolean> {
  try {
    const response = await fetch(`${API_URL}/auth/refresh`, {
      method: 'POST',
      credentials: 'include',
    });
    if (response.ok) {
      dispatch(sessionStarted((await response.json()) as Session));
      return true;
    }
  } catch {
    // Network failure: treated as no session.
  }
  dispatch(sessionEnded());
  return false;
}

/**
 * Single-flight refresh. The refresh token rotates, so two parallel calls would look like token
 * reuse; the Web Lock also serializes refreshes across browser tabs.
 */
export function refreshSession(dispatch: Dispatch): Promise<boolean> {
  inFlight ??= (
    navigator.locks
      ? navigator.locks.request('auth-refresh', () => requestRefresh(dispatch))
      : requestRefresh(dispatch)
  ).finally(() => {
    inFlight = null;
  }) as Promise<boolean>;
  return inFlight;
}
