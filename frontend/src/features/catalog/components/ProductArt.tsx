import { BallIcon, ChipIcon, CupIcon, HomeIcon, LampIcon, TagIcon } from '../../../shared/components/icons';
import { cn } from '../../../shared/components/styles';

/** Products have no photos, so each category gets its own illustration and color. */
const ART: Record<string, { Icon: typeof TagIcon; tone: string }> = {
  hogar: { Icon: HomeIcon, tone: 'bg-rose-100 text-rose-700' },
  cocina: { Icon: CupIcon, tone: 'bg-amber-100 text-amber-700' },
  oficina: { Icon: LampIcon, tone: 'bg-sky-100 text-sky-700' },
  tecnología: { Icon: ChipIcon, tone: 'bg-violet-100 text-violet-700' },
  deporte: { Icon: BallIcon, tone: 'bg-lime-100 text-lime-700' },
};
const OTHER = { Icon: TagIcon, tone: 'bg-brand-50 text-brand-700' };

export function ProductArt({ category, className }: { category?: string; className?: string }) {
  const { Icon, tone } = ART[category?.toLowerCase() ?? ''] ?? OTHER;
  return (
    <div aria-hidden="true" className={cn('grid shrink-0 place-items-center', tone, className)}>
      <Icon className="size-1/2" strokeWidth="1.2" />
    </div>
  );
}
