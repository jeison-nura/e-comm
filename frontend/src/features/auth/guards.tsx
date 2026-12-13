import { Navigate, Outlet, useLocation } from 'react-router';
import { useAppSelector } from '../../app/hooks';
import type { Role } from '../../shared/types';

export const homeFor = (role?: Role) => (role === 'ADMIN' ? '/admin/products' : '/products');

export function HomeRedirect() {
  const user = useAppSelector((s) => s.auth.user);
  return <Navigate to={homeFor(user?.role)} replace />;
}

/** User experience only: the backend enforces authorization. */
export function RequireRole({ role }: { role: Role }) {
  const user = useAppSelector((s) => s.auth.user);
  const location = useLocation();
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  if (user.role !== role) return <Navigate to={homeFor(user.role)} replace />;
  return <Outlet />;
}
