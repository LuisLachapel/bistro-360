import { cva, type VariantProps } from 'class-variance-authority';
import { type HTMLAttributes, forwardRef } from 'react';
import { cn } from '@/shared/utils/cn';

const badgeVariants = cva(
  'inline-flex items-center gap-1.5 font-medium rounded-full',
  {
    variants: {
      variant: {
        primary: 'bg-primary-container/10 text-primary-container border border-primary-container/20',
        secondary: 'bg-neutral-surface-muted text-text-deep border border-neutral-border',
        success: 'bg-success/10 text-success border border-success/20',
        warning: 'bg-warning/10 text-warning border border-warning/20',
        error: 'bg-error/10 text-error border border-error/20',
        info: 'bg-info/10 text-info border border-info/20',
        neutral: 'bg-neutral-surface-muted text-neutral-muted border border-neutral-border',
      },
      size: {
        sm: 'px-2 py-0.5 text-label-sm',
        md: 'px-2.5 py-1 text-label-md',
        lg: 'px-3 py-1 text-label-lg',
      },
    },
    defaultVariants: { variant: 'neutral', size: 'md' },
  }
);

interface BadgeProps extends HTMLAttributes<HTMLSpanElement>, VariantProps<typeof badgeVariants> {}

export const Badge = forwardRef<HTMLSpanElement, BadgeProps>(
  ({ className, variant, size, children, ...props }, ref) => (
    <span
      ref={ref}
      className={cn(badgeVariants({ variant, size, className }))}
      {...props}
    >
      {children}
    </span>
  )
);
Badge.displayName = 'Badge';