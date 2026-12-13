import { Button } from '../../../shared/components/ui';
import { MAX_QUANTITY } from '../../../shared/config';

/** "+" stops at the units in stock; it stays disabled while the stock is unknown. */
export function QuantityStepper(props: {
  name: string;
  quantity: number;
  stock: number | undefined;
  min?: number;
  onChange: (quantity: number) => void;
}) {
  const { name, quantity, stock, min = 1, onChange } = props;
  return (
    <div className="flex items-center justify-center gap-3">
      <Button
        variant="secondary"
        aria-label={`Quitar una unidad de ${name}`}
        disabled={quantity <= min}
        onClick={() => onChange(quantity - 1)}
      >
        −
      </Button>
      <span className="min-w-6 text-center font-bold" aria-label={`Cantidad de ${name}`}>
        {quantity}
      </span>
      <Button
        variant="secondary"
        aria-label={`Agregar una unidad de ${name}`}
        disabled={quantity >= Math.min(stock ?? 0, MAX_QUANTITY)}
        onClick={() => onChange(quantity + 1)}
      >
        +
      </Button>
    </div>
  );
}
