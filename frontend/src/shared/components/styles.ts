export const cn = (...classes: (string | false | undefined)[]) => classes.filter(Boolean).join(' ');

const BUTTON_BASE =
  'inline-flex cursor-pointer items-center justify-center gap-2 rounded-full text-sm font-semibold transition-colors disabled:cursor-not-allowed disabled:opacity-45';

const BUTTON_VARIANTS = {
  primary: 'bg-brand-600 px-5 py-2.5 text-white hover:bg-brand-700',
  secondary: 'border border-brand-100 bg-white px-4 py-2 text-brand-700 hover:bg-brand-50',
};

export type ButtonVariant = keyof typeof BUTTON_VARIANTS;

/** For links that look like buttons. */
export const buttonStyles = (variant: ButtonVariant = 'primary') =>
  cn(BUTTON_BASE, BUTTON_VARIANTS[variant]);

export const cardStyles = 'rounded-2xl border border-brand-100 bg-white p-5';

export const inputStyles =
  'w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm focus:border-brand-600';
