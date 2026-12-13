import { CURRENCY, LOCALE } from '../config';

const money = new Intl.NumberFormat(LOCALE, { style: 'currency', currency: CURRENCY });
const date = new Intl.DateTimeFormat(LOCALE, { dateStyle: 'medium', timeStyle: 'short' });

export const formatMoney = (value: number) => money.format(value);
export const formatDate = (iso: string) => date.format(new Date(iso));
