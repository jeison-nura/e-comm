interface Problem {
  detail?: string;
  code?: string;
  productId?: string;
  productIds?: string[];
  errors?: Record<string, string>;
}

export interface ApiError {
  status: number | 'NETWORK';
  message: string;
  code?: string;
  productIds: string[];
}

const MESSAGES: Record<number, string> = {
  400: 'Revisa los datos ingresados.',
  401: 'Tu sesión no es válida. Ingresa de nuevo.',
  403: 'No tienes permiso para esta acción.',
  404: 'No encontramos lo que buscas.',
  409: 'La operación entra en conflicto con el estado actual.',
  429: 'Demasiados intentos. Espera un momento y vuelve a probar.',
};

export function toApiError(error: unknown): ApiError {
  const { status, data } = (error ?? {}) as { status?: unknown; data?: Problem };
  if (typeof status !== 'number') {
    return { status: 'NETWORK', message: 'No pudimos conectar con el servidor.', productIds: [] };
  }
  const fieldErrors = data?.errors ? Object.entries(data.errors) : [];
  return {
    status,
    code: data?.code,
    productIds: data?.productIds ?? (data?.productId ? [data.productId] : []),
    message: fieldErrors.length
      ? fieldErrors.map(([field, text]) => `${field}: ${text}`).join('. ')
      : (MESSAGES[status] ?? 'Ocurrió un error inesperado.'),
  };
}
