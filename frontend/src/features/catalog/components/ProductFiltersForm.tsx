import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router';
import { Field } from '../../../shared/components/ui';
import { useDebounce } from '../../../shared/hooks/useDebounce';
import { useGetProductsQuery, type ProductFilters } from '../api/catalogApi';
import { cardStyles, cn, inputStyles } from '../../../shared/components/styles';

/** Filters live in the URL so they survive reloads and can be shared. */
export function useProductFilters(): [ProductFilters, (key: string, value: string) => void] {
  const [params, setParams] = useSearchParams();
  const filters: ProductFilters = {
    name: params.get('name') ?? '',
    category: params.get('category') ?? '',
    minPrice: params.get('minPrice') ?? '',
    maxPrice: params.get('maxPrice') ?? '',
    sort: params.get('sort') ?? 'name,asc',
    page: Math.max(0, Number(params.get('page')) || 0),
  };
  const update = (key: string, value: string) =>
    setParams(
      (current) => {
        const next = new URLSearchParams(current);
        if (value) next.set(key, value);
        else next.delete(key);
        if (key !== 'page') next.delete('page');
        return next;
      },
      { replace: true },
    );
  return [filters, update];
}

function CategoryChips({ selected, onSelect }: { selected: string; onSelect: (category: string) => void }) {
  // Known limit: categories come from the first 100 active products; add an endpoint beyond that.
  const { data } = useGetProductsQuery({ size: 100 });
  const categories = [...new Set(data?.content.map((p) => p.category))].sort();

  return (
    <div role="group" aria-label="Filtrar por categoría" className="flex flex-wrap gap-2">
      {['', ...categories].map((category) => (
        <button
          key={category}
          type="button"
          aria-pressed={selected === category}
          className="cursor-pointer rounded-full border border-brand-100 bg-white px-4 py-1.5 text-sm font-semibold text-brand-700 capitalize hover:bg-brand-50 aria-pressed:border-brand-600 aria-pressed:bg-brand-600 aria-pressed:text-white"
          onClick={() => onSelect(category)}
        >
          {category || 'Todo'}
        </button>
      ))}
    </div>
  );
}

export function ProductFiltersForm({
  filters,
  onChange,
}: {
  filters: ProductFilters;
  onChange: (key: string, value: string) => void;
}) {
  const [name, setName] = useState(filters.name ?? '');
  const debounced = useDebounce(name);

  useEffect(() => {
    if (debounced !== (filters.name ?? '')) onChange('name', debounced);
    // Only typing should trigger this; URL changes must not overwrite the input.
  }, [debounced]);

  return (
    <search className="mb-6 block space-y-3">
      <CategoryChips selected={filters.category ?? ''} onSelect={(category) => onChange('category', category)} />
      <div className={cn(cardStyles, 'grid gap-3 sm:grid-cols-2 lg:grid-cols-[2fr_1fr_1fr_1fr]')}>
      <Field label="Nombre" value={name} onChange={(e) => setName(e.target.value)} />
      <Field
        label="Precio mínimo"
        type="number"
        min="0"
        value={filters.minPrice}
        onChange={(e) => onChange('minPrice', e.target.value)}
      />
      <Field
        label="Precio máximo"
        type="number"
        min="0"
        value={filters.maxPrice}
        onChange={(e) => onChange('maxPrice', e.target.value)}
      />
      <div>
        <label htmlFor="product-sort" className="mb-1 block text-sm font-medium">
          Orden
        </label>
        <select
          id="product-sort"
          className={inputStyles}
          value={filters.sort}
          onChange={(e) => onChange('sort', e.target.value)}
        >
          <option value="name,asc">Nombre</option>
          <option value="price,asc">Menor precio</option>
          <option value="price,desc">Mayor precio</option>
          <option value="createdAt,desc">Más recientes</option>
        </select>
      </div>
      </div>
    </search>
  );
}
