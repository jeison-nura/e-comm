import { zodResolver } from '@hookform/resolvers/zod';
import { useForm } from 'react-hook-form';
import { useNavigate } from 'react-router';
import { z } from 'zod';
import { toApiError } from '../../../shared/api/errors';
import { Button, ErrorAlert, Field } from '../../../shared/components/ui';
import { useRegisterMutation } from '../authApi';
import { AuthShell } from '../../../shared/components/AuthShell';

const schema = z.object({
  name: z.string().trim().min(1, 'Ingresa tu nombre').max(100),
  email: z.email('Ingresa un email válido'),
  password: z.string().min(8, 'Mínimo 8 caracteres').max(72, 'Máximo 72 caracteres'),
});

export function RegisterPage() {
  const navigate = useNavigate();
  const [signUp, { isLoading, error }] = useRegisterMutation();
  const { register, handleSubmit, formState } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { name: '', email: '', password: '' },
  });

  const submit = handleSubmit(async (values) => {
    const result = await signUp(values);
    if (!result.error) navigate('/login', { state: { registered: true } });
  });

  return (
    <AuthShell>
      <form className="space-y-4 p-6 sm:p-10" onSubmit={submit} noValidate>
        <h1 className="text-3xl font-bold">Crear cuenta</h1>
        <ErrorAlert
          error={error}
          message={error && toApiError(error).status === 409 ? 'Ese email ya está registrado.' : undefined}
        />
        <Field label="Nombre" autoComplete="name" {...register('name')} error={formState.errors.name?.message} />
        <Field label="Email" type="email" autoComplete="email" {...register('email')} error={formState.errors.email?.message} />
        <Field
          label="Contraseña"
          type="password"
          autoComplete="new-password"
          {...register('password')}
          error={formState.errors.password?.message}
        />
        <Button className="w-full" disabled={isLoading}>
          {isLoading ? 'Creando…' : 'Registrarme'}
        </Button>
      </form>
    </AuthShell>
  );
}
