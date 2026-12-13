import { zodResolver } from '@hookform/resolvers/zod';
import { skipToken } from '@reduxjs/toolkit/query';
import { useForm } from 'react-hook-form';
import { useNavigate, useParams } from 'react-router';
import { z } from 'zod';
import { toApiError } from '../../../shared/api/errors';
import { Button, ErrorAlert, Field, Spinner, TextAreaField } from '../../../shared/components/ui';
import {
  useCreateProductMutation,
  useGetAdminProductQuery,
  useUpdateProductMutation,
} from '../api/catalogApi';
import { cardStyles, cn } from '../../../shared/components/styles';

export const productSchema = z.object({
  name: z.string().trim().min(1, 'Ingresa el nombre').max(150),
  description: z.string().trim().min(1, 'Ingresa la descripción').max(2000),
  category: z.string().trim().min(1, 'Ingresa la categoría').max(80),
  price: z
    .number('Ingresa un precio')
    .positive('El precio debe ser mayor que cero')
    .multipleOf(0.01, 'Máximo dos decimales'),
  active: z.boolean(),
});

export function ProductFormPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const existing = useGetAdminProductQuery(id ?? skipToken);
  const [create, creation] = useCreateProductMutation();
  const [update, modification] = useUpdateProductMutation();
  const product = existing.data;
  const { register, handleSubmit, formState } = useForm<z.infer<typeof productSchema>>({
    resolver: zodResolver(productSchema),
    defaultValues: { name: '', description: '', category: '', price: undefined, active: true },
    // Reloads the fields if the server version changes (for example after a 409).
    values: product && {
      name: product.name,
      description: product.description,
      category: product.category,
      price: product.price,
      active: product.active,
    },
  });

  const submit = handleSubmit(async ({ active, ...values }) => {
    const result = product
      ? await update({ ...values, id: product.id, active, version: product.version })
      : await create(values);
    if (!result.error) navigate('/admin/products');
  });

  if (id && existing.isLoading) return <Spinner />;
  if (id && !product) return <ErrorAlert error={existing.error} />;

  const error = creation.error ?? modification.error;
  return (
    <form className={cn(cardStyles, 'mx-auto max-w-xl space-y-4')} onSubmit={submit} noValidate>
      <h1 className="text-2xl font-bold">{id ? 'Editar producto' : 'Nuevo producto'}</h1>
      <ErrorAlert
        error={error}
        message={
          error && toApiError(error).status === 409
            ? 'Otra persona modificó este producto. Se cargó la versión actual; revisa y vuelve a guardar.'
            : undefined
        }
      />
      <Field label="Nombre" {...register('name')} error={formState.errors.name?.message} />
      <TextAreaField label="Descripción" {...register('description')} error={formState.errors.description?.message} />
      <Field label="Categoría" {...register('category')} error={formState.errors.category?.message} />
      <Field
        label="Precio"
        type="number"
        step="0.01"
        {...register('price', { valueAsNumber: true })}
        error={formState.errors.price?.message}
      />
      {id ? (
        <label className="flex items-center gap-2 text-sm">
          <input type="checkbox" {...register('active')} /> Activo
        </label>
      ) : (
        <p className="text-sm text-slate-500">El producto se crea sin existencias; repónlo desde Inventario.</p>
      )}
      <Button disabled={creation.isLoading || modification.isLoading}>
        Guardar
      </Button>
    </form>
  );
}
