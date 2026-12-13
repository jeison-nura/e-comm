import { Link, NavLink, Outlet, useNavigate } from 'react-router';
import { useLogoutMutation } from '../features/auth/authApi';
import { BoxIcon, CartIcon, GridIcon, LogoutIcon, ReceiptIcon, TagIcon, UserIcon } from '../shared/components/icons';
import { cn } from '../shared/components/styles';
import { useAppSelector } from './hooks';

const NAV = {
  ADMIN: [
    ['/admin/products', 'Productos', TagIcon],
    ['/admin/inventory', 'Inventario', BoxIcon],
    ['/products', 'Catálogo', GridIcon],
  ],
  CUSTOMER: [
    ['/products', 'Catálogo', GridIcon],
    ['/orders', 'Mis órdenes', ReceiptIcon],
    ['/cart', 'Carrito', CartIcon],
  ],
  ANONYMOUS: [
    ['/products', 'Catálogo', GridIcon],
    ['/login', 'Ingresar', UserIcon],
    ['/register', 'Registrarse', TagIcon],
  ],
} as const;

const itemStyles = 'relative flex cursor-pointer items-center gap-2 rounded-full px-3 py-2 text-sm font-semibold transition-colors';
const linkClass = ({ isActive }: { isActive: boolean }) =>
  cn(itemStyles, isActive ? 'bg-white text-brand-900' : 'text-brand-100 hover:bg-white/10');

export function Layout() {
  const user = useAppSelector((s) => s.auth.user);
  const count = useAppSelector((s) => s.cart.items.reduce((n, i) => n + i.quantity, 0));
  const [logout, { isLoading }] = useLogoutMutation();
  const navigate = useNavigate();

  return (
    <div className="flex min-h-screen flex-col">
      <header className="sticky top-0 z-10 bg-brand-900">
        <nav className="mx-auto flex max-w-6xl flex-wrap items-center gap-2 px-4 py-3">
          <Link to="/" className="mr-auto flex items-center gap-2 font-display text-xl font-bold text-white">
            <span className="grid size-9 place-items-center rounded-xl bg-accent text-brand-900">
              <TagIcon />
            </span>
            Almacén
          </Link>
          {NAV[user?.role ?? 'ANONYMOUS'].map(([to, label, Icon]) => (
            <NavLink key={to} to={to} className={linkClass} aria-label={to === '/cart' ? `${label} (${count})` : label}>
              <Icon />
              <span className="max-md:hidden">{label}</span>
              {to === '/cart' && count > 0 && (
                <span aria-hidden="true" className="absolute -top-1 -right-1 grid h-5 min-w-5 place-items-center rounded-full bg-accent px-1 text-xs font-bold text-brand-900">
                  {count}
                </span>
              )}
            </NavLink>
          ))}
          {user && (
            <button
              className={cn(itemStyles, 'text-brand-100 hover:bg-white/10')}
              aria-label={`Salir (${user.name})`}
              title={`Salir (${user.name})`}
              disabled={isLoading}
              onClick={async () => {
                await logout();
                navigate('/login');
              }}
            >
              <LogoutIcon />
              <span className="max-lg:hidden">Salir ({user.name})</span>
            </button>
          )}
        </nav>
      </header>
      <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-8">
        <Outlet />
      </main>
      <footer className="border-t border-brand-100 py-6 text-center text-sm text-slate-500">
        Almacén. Cosas útiles para la casa y el escritorio.
      </footer>
    </div>
  );
}
