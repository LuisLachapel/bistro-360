import { Slot } from '@radix-ui/react-slot';
import { cva, type VariantProps } from 'class-variance-authority';
import { type ButtonHTMLAttributes, forwardRef } from 'react';
import { cn } from '@/shared/utils/cn';

const buttonVariants = cva(
  'inline-flex items-center justify-center gap-2 font-medium transition-colors ' +
  'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary-container ' +
  'disabled:pointer-events-none disabled:opacity-45 min-h-[48px] px-4 rounded-md',
  {
    variants: {
      variant: {
        primary: 'bg-primary-container text-white hover:bg-brand-forest-hover active:scale-[0.98]',
        accent: 'bg-accent-terracotta text-white hover:bg-secondary active:scale-[0.98]',
        secondary: 'bg-neutral-surface-muted text-text-deep border border-neutral-border hover:bg-surface-container-high',
        outline: 'border border-neutral-border bg-transparent hover:bg-surface-container-low',
        ghost: 'bg-transparent hover:bg-surface-container-low',
        destructive: 'bg-destructive text-white hover:bg-error active:scale-[0.98]',
      },
      size: {
        sm: 'h-9 px-3 text-label-md',
        md: 'h-11 px-4 text-label-lg',
        lg: 'h-13 px-6 text-title',
        icon: 'h-11 w-11',
      },
    },
    defaultVariants: { variant: 'primary', size: 'md' },
  }
);

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement>, VariantProps<typeof buttonVariants> {
  asChild?: boolean;
  loading?: boolean;
  className?: string;
}

export const Button = forwardRef<HTMLButtonElement, ButtonProps>(
  ({ className, variant, size, asChild = false, loading, children, disabled, ...props }, ref) => {
    const Comp = asChild ? Slot : 'button';
    return (
      <Comp
        ref={ref}
        className={cn(buttonVariants({ variant, size, className }))}
        disabled={disabled || loading}
        aria-busy={loading}
        {...props}
      >
        {loading && <span className="h-4 w-4 animate-spin rounded-full border-2 border-current border-t-transparent" />}
        {children}
      </Comp>
    );
  }
);
Button.displayName = 'Button';