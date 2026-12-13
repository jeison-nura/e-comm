import { zodResolver } from '@hookform/resolvers/zod';
import { useForm } from 'react-hook-form';
import { Navigate, useLocation } from 'react-router';
import { z } from 'zod';
import { useAppSelector } from '../../../app/hooks';
import { toApiError } from '../../../shared/api/errors';
import { Alert, Button, ErrorAlert, Field } from '../../../shared/components/ui';
import { useLoginMutation } from '../authApi';
import { homeFor } from '../guards';
import { AuthShell } from '../../../shared/components/AuthShell';

const schema = z.object({
  email: z.email('Ingresa un email válido'),
  password: z.string().min(1, 'Ingresa tu contraseña'),
});

export function LoginPage() {
  const user = useAppSelector((s) => s.auth.user);
  const location = useLocation();
  const state = location.state as { from?: string; registered?: boolean } | null;
  const [login, { isLoading, error }] = useLoginMutation();
  const { register, handleSubmit, formState } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { email: '', password: '' },
  });

  if (user) return <Navigate to={state?.from ?? homeFor(user.role)} replace />;

  return (
    <AuthShell>
      <form className="space-y-4 p-6 sm:p-10" onSubmit={handleSubmit((v) => login(v))} noValidate>
        <h1 className="text-3xl font-bold">Ingresar</h1>
        {state?.registered && <Alert tone="success" message="Cuenta creada. Ya puedes ingresar." />}
        <ErrorAlert
          error={error}
          message={error && toApiError(error).status === 401 ? 'Email o contraseña incorrectos.' : undefined}
        />
        <Field label="Email" type="email" autoComplete="email" {...register('email')} error={formState.errors.email?.message} />
        <Field
          label="Contraseña"
          type="password"
          autoComplete="current-password"
          {...register('password')}
          error={formState.errors.password?.message}
        />
        <Button className="w-full" disabled={isLoading}>
          {isLoading ? 'Ingresando…' : 'Ingresar'}
        </Button>
      </form>
    </AuthShell>
  );
}
