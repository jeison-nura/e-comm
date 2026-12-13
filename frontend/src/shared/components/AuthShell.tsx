import type { ReactNode } from 'react';
import { ProductArt } from '../../features/catalog/components/ProductArt';

export function AuthShell({ children }: { children: ReactNode }) {
  return (
    <div className="mx-auto grid max-w-4xl overflow-hidden rounded-3xl border border-brand-100 bg-white md:grid-cols-2">
      <div className="hidden flex-col justify-between gap-8 bg-brand-600 p-10 text-white md:flex">
        <p className="font-display text-3xl font-bold text-balance">Lo que tu casa y tu escritorio necesitan.</p>
        <div aria-hidden="true" className="grid grid-cols-3 gap-3">
          {['hogar', 'cocina', 'oficina', 'tecnología', 'deporte', ''].map((category) => (
            <ProductArt key={category} category={category} className="aspect-square rounded-2xl" />
          ))}
        </div>
      </div>
      {children}
    </div>
  );
}
