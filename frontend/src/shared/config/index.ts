/** Build-time settings (VITE_* variables) with defaults. */
const env = import.meta.env;

/** An unset or empty variable means "use the default". */
export const setting = (value: string | undefined, fallback: string) => value || fallback;

export const API_URL = new URL(setting(env.VITE_API_URL, '/api'), window.location.origin).toString();
export const LOCALE = setting(env.VITE_LOCALE, 'es-CO');
export const CURRENCY = setting(env.VITE_CURRENCY, 'USD');
/** Keep in line with the backend's ORDER_MAX_QUANTITY, which is the one that is enforced. */
export const MAX_QUANTITY = Number(setting(env.VITE_MAX_ITEM_QUANTITY, '1000'));
/** Keep in line with the backend's MAX_RESTOCK_QUANTITY. */
export const MAX_RESTOCK = Number(setting(env.VITE_MAX_RESTOCK_QUANTITY, '1000000'));
