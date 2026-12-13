import { useId, type ButtonHTMLAttributes, type InputHTMLAttributes, type ReactNode, type TextareaHTMLAttributes } from 'react';
import { BoxIcon } from './icons';
import { toApiError } from '../api/errors';
import { buttonStyles, cardStyles, cn, inputStyles, type ButtonVariant } from './styles';

export function Button({
  variant,
  className,
  ...props
}: ButtonHTMLAttributes<HTMLButtonElement> & { variant?: ButtonVariant }) {
  return <button className={cn(buttonStyles(variant), className)} {...props} />;
}

export function Spinner({ label = 'Cargando…' }: { label?: string }) {
  return (
    <p role="status" className="py-8 text-center text-sm text-slate-500">
      {label}
    </p>
  );
}

const ALERT = {
  error: { role: 'alert', colors: 'border-red-200 bg-red-50 text-red-800' },
  success: { role: 'status', colors: 'border-green-200 bg-green-50 text-green-800' },
};

export function Alert({ message, tone = 'error' }: { message: string; tone?: 'error' | 'success' }) {
  return (
    <p role={ALERT[tone].role} className={cn('rounded-md border p-3 text-sm', ALERT[tone].colors)}>
      {message}
    </p>
  );
}

export function ErrorAlert({ error, message }: { error: unknown; message?: string }) {
  return error ? <Alert message={message ?? toApiError(error).message} /> : null;
}

export function EmptyState({ message, children }: { message: string; children?: ReactNode }) {
  return (
    <div className={cn(cardStyles, 'flex flex-col items-center gap-4 py-14 text-center')}>
      <span className="grid size-16 place-items-center rounded-full bg-brand-50 text-brand-600">
        <BoxIcon className="size-8" />
      </span>
      <p className="text-slate-600">{message}</p>
      {children}
    </div>
  );
}

type FieldProps = { label: string; error?: string } & InputHTMLAttributes<HTMLInputElement>;

export function Field({ label, error, ...input }: FieldProps) {
  const id = useId();
  return (
    <div>
      <label htmlFor={id} className="mb-1 block text-sm font-medium">
        {label}
      </label>
      <input id={id} className={inputStyles} aria-invalid={!!error} aria-describedby={`${id}-e`} {...input} />
      {error && (
        <p id={`${id}-e`} className="mt-1 text-xs text-red-700">
          {error}
        </p>
      )}
    </div>
  );
}

type AreaProps = { label: string; error?: string } & TextareaHTMLAttributes<HTMLTextAreaElement>;

export function TextAreaField({ label, error, ...area }: AreaProps) {
  const id = useId();
  return (
    <div>
      <label htmlFor={id} className="mb-1 block text-sm font-medium">
        {label}
      </label>
      <textarea id={id} rows={4} className={inputStyles} aria-invalid={!!error} {...area} />
      {error && <p className="mt-1 text-xs text-red-700">{error}</p>}
    </div>
  );
}

export function Pagination(props: {
  page: number;
  totalPages: number;
  onChange: (page: number) => void;
}) {
  if (props.totalPages <= 1) return null;
  return (
    <div className="mt-4 flex items-center justify-center gap-3 text-sm">
      <Button variant="secondary" disabled={props.page <= 0} onClick={() => props.onChange(props.page - 1)}>
        Anterior
      </Button>
      <span>
        Página {props.page + 1} de {props.totalPages}
      </span>
      <Button
        variant="secondary"
        disabled={props.page + 1 >= props.totalPages}
        onClick={() => props.onChange(props.page + 1)}
      >
        Siguiente
      </Button>
    </div>
  );
}
