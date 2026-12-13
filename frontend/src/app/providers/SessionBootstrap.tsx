import { useEffect, type ReactNode } from 'react';
import { refreshSession } from '../../shared/api/session';
import { Spinner } from '../../shared/components/ui';
import { useAppDispatch, useAppSelector } from '../hooks';

/** Restores the session from the HttpOnly cookie before rendering any route. */
export function SessionBootstrap({ children }: { children: ReactNode }) {
  const status = useAppSelector((s) => s.auth.status);
  const dispatch = useAppDispatch();

  useEffect(() => {
    // Safe under StrictMode double effects: concurrent calls share one request.
    void refreshSession(dispatch);
  }, [dispatch]);

  return status === 'checking' ? <Spinner label="Cargando sesión…" /> : children;
}
