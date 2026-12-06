import { cn } from '@/shared/utils/cn';
import { type HTMLAttributes, forwardRef } from 'react';

interface SkeletonProps extends HTMLAttributes<HTMLDivElement> {
  variant?: 'text' | 'circular' | 'rectangular';
  width?: string | number;
  height?: string | number;
  lines?: number;
}

export const Skeleton = forwardRef<HTMLDivElement, SkeletonProps>(
  ({ className, variant = 'text', width, height, lines = 1, ...props }, ref) => {
    if (variant === 'circular') {
      return (
        <div
          ref={ref}
          className={cn('rounded-full bg-neutral-surface-muted animate-pulse', className)}
          style={{ width, height }}
          {...props}
        />
      );
    }

    if (variant === 'rectangular') {
      return (
        <div
          ref={ref}
          className={cn('rounded-md bg-neutral-surface-muted animate-pulse', className)}
          style={{ width, height }}
          {...props}
        />
      );
    }

    // text variant - multiple lines
    return (
      <div ref={ref} className={cn('space-y-2', className)} {...props}>
        {Array.from({ length: lines }).map((_, i) => (
          <div
            key={i}
            className={cn('h-4 bg-neutral-surface-muted animate-pulse rounded', i === lines - 1 && 'w-3/4')}
            style={{ width: i === lines - 1 ? width : undefined }}
          />
        ))}
      </div>
    );
  }
);
Skeleton.displayName = 'Skeleton';

export function SkeletonCard() {
  return (
    <div className="bg-white border border-neutral-border rounded-lg shadow-elevation-1 p-4 space-y-4">
      <Skeleton variant="rectangular" width="40%" height="24px" />
      <Skeleton variant="text" lines={3} />
      <Skeleton variant="rectangular" width="60%" height="120px" />
      <div className="flex gap-2">
        <Skeleton variant="rectangular" width="80px" height="36px" />
        <Skeleton variant="rectangular" width="80px" height="36px" />
      </div>
    </div>
  );
}

export function SkeletonTableRow(columns: number = 4) {
  return (
    <tr className="border-b border-neutral-border/50">
      {Array.from({ length: columns }).map((_, i) => (
        <td key={i} className="px-4 py-3">
          <Skeleton variant="text" width={i === 0 ? '60%' : '80%'} />
        </td>
      ))}
    </tr>
  );
}