import { cva, type VariantProps } from 'class-variance-authority';
import { type HTMLAttributes, forwardRef } from 'react';
import { cn } from '@/shared/utils/cn';
import { XIcon } from './Icon';

const chipVariants = cva(
  'inline-flex items-center gap-1.5 font-medium rounded-full transition-colors',
  {
    variants: {
      variant: {
        active: 'bg-success/10 text-success border border-success/20',
        inactive: 'bg-neutral-surface-muted text-neutral-muted border border-neutral-border',
        pending: 'bg-warning/10 text-warning border border-warning/20',
      },
      size: {
        sm: 'px-2.5 py-1 text-label-sm',
        md: 'px-3 py-1.5 text-label-md',
        lg: 'px-4 py-2 text-label-lg',
      },
    },
    defaultVariants: { variant: 'inactive', size: 'md' },
  }
);

interface ChipProps extends HTMLAttributes<HTMLSpanElement>, VariantProps<typeof chipVariants> {
  dot?: boolean;
  onRemove?: () => void;
  removable?: boolean;
}

export const Chip = forwardRef<HTMLSpanElement, ChipProps>(
  ({ className, variant, size, dot, onRemove, removable, children, ...props }, ref) => (
    <span
      ref={ref}
      className={cn(chipVariants({ variant, size, className }))}
      {...props}
    >
      {dot && (
        <span
          className={cn(
            'w-2 h-2 rounded-full flex-shrink-0',
            variant === 'active' && 'bg-success',
            variant === 'inactive' && 'bg-neutral-muted',
            variant === 'pending' && 'bg-warning'
          )}
        />
      )}
      <span>{children}</span>
      {removable && onRemove && (
        <button
          type="button"
          onClick={onRemove}
          className="flex-shrink-0 p-0.5 rounded hover:bg-black/10 transition-colors"
          aria-label="Eliminar"
        >
          <XIcon className="h-4 w-4" />
        </button>
      )}
    </span>
  )
);
Chip.displayName = 'Chip';