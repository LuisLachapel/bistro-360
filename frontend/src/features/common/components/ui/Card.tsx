import { type HTMLAttributes, forwardRef } from 'react';
import { cn } from '@/shared/utils/cn';

export const Card = forwardRef<HTMLDivElement, HTMLAttributes<HTMLDivElement>>(
  ({ className, ...props }, ref) => (
    <div
      ref={ref}
      className={cn(
        'bg-white border border-neutral-border rounded-lg shadow-elevation-1',
        className
      )}
      {...props}
    />
  )
);
Card.displayName = 'Card';