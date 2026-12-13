import { zodResolver } from '@hookform/resolvers/zod';
import { skipToken } from '@reduxjs/toolkit/query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { Button, ErrorAlert, Field } from '../../../shared/components/ui';
import { MAX_RESTOCK } from '../../../shared/config';
import type { StockLevel } from '../../../shared/types';
import { formatDate } from '../../../shared/utils/format';
import { useGetMovementsQuery, useRestockMutation } from '../api/inventoryApi';
import { cardStyles, cn } from '../../../shared/components/styles';

const stockTone = (quantity: number) => {
  if (quantity === 0) return 'bg-red-100 text-red-800';
  return quantity <= 5 ? 'bg-amber-100 text-amber-800' : 'bg-green-100 text-green-800';
};

const schema = z.object({
  quantity: z
    .number('Ingresa una cantidad')
    .int('Debe ser un número entero')
    .min(1, 'Mínimo 1')
    .max(MAX_RESTOCK, 'Cantidad demasiado grande'),
  note: z.string().max(255),
});

export function StockRow({ stock }: { stock: StockLevel }) {
  const [open, setOpen] = useState(false);
  const [restock, { isLoading, error }] = useRestockMutation();
  const movements = useGetMovementsQuery(open ? stock.productId : skipToken);
  const { register, handleSubmit, reset, formState } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { quantity: undefined, note: '' },
  });

  const submit = handleSubmit(async (values) => {
    // Sends an increment, never a new total.
    const result = await restock({ productId: stock.productId, ...values });
    if (!result.error) reset();
  });

  return (
    <li className={cardStyles}>
      <div className="flex flex-wrap items-center gap-3">
        <p className="mr-auto font-medium">
          {stock.productName}
          {!stock.active && <span className="ml-2 text-xs text-red-700">(inactivo)</span>}
        </p>
        <p className={cn('rounded-full px-3 py-1 text-sm', stockTone(stock.availableQuantity))}>
          Existencias: <strong>{stock.availableQuantity}</strong>
        </p>
        <Button variant="secondary" aria-expanded={open} onClick={() => setOpen(!open)}>
          {open ? 'Cerrar' : 'Reponer'}
        </Button>
      </div>
      {open && (
        <div className="mt-3 space-y-3 border-t border-slate-200 pt-3">
          <form className="grid items-start gap-3 sm:grid-cols-[10rem_1fr_auto]" onSubmit={submit} noValidate>
            <Field
              label="Unidades a agregar"
              type="number"
              {...register('quantity', { valueAsNumber: true })}
              error={formState.errors.quantity?.message}
            />
            <Field label="Nota (opcional)" {...register('note')} />
            <Button className="sm:mt-6" disabled={isLoading}>
              Agregar stock
            </Button>
          </form>
          <ErrorAlert error={error} />
          <ul className="text-xs text-slate-600">
            {movements.data?.map((m) => (
              <li key={m.id}>
                {formatDate(m.createdAt)} · {m.type === 'RESTOCK' ? 'Reposición' : 'Venta'} ·{' '}
                {m.quantityDelta > 0 ? `+${m.quantityDelta}` : m.quantityDelta}
                {m.note ? ` · ${m.note}` : ''}
              </li>
            ))}
          </ul>
        </div>
      )}
    </li>
  );
}
