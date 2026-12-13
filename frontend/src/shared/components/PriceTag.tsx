import { formatMoney } from '../utils/format';
import { cn } from './styles';

export function PriceTag({ price, className }: { price: number; className?: string }) {
  return (
    <p
      className={cn(
        'relative w-fit bg-accent py-1 pr-3 pl-7 font-display text-lg font-bold text-ink [clip-path:polygon(14px_0,100%_0,100%_100%,14px_100%,0_50%)]',
        className,
      )}
    >
      <span aria-hidden="true" className="absolute top-1/2 left-3 size-2 -translate-y-1/2 rounded-full bg-white" />
      {formatMoney(price)}
    </p>
  );
}
