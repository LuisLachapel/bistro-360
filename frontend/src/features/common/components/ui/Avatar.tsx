import { cva, type VariantProps } from 'class-variance-authority';
import { type HTMLAttributes, forwardRef, useState } from 'react';
import { cn } from '@/shared/utils/cn';
import { PersonIcon } from './Icon';

const avatarVariants = cva(
  'inline-flex items-center justify-center font-medium rounded-full bg-neutral-surface-muted text-neutral-muted overflow-hidden',
  {
    variants: {
      size: {
        xs: 'w-6 h-6 text-label-sm',
        sm: 'w-8 h-8 text-label-md',
        md: 'w-10 h-10 text-label-lg',
        lg: 'w-12 h-12 text-title',
        xl: 'w-16 h-16 text-display',
      },
    },
    defaultVariants: { size: 'md' },
  }
);

interface AvatarProps extends HTMLAttributes<HTMLDivElement>, VariantProps<typeof avatarVariants> {
  src?: string | null;
  alt?: string;
  fallback?: string;
}

function getInitials(name: string): string {
  return name
    .split(' ')
    .map((n) => n[0])
    .join('')
    .toUpperCase()
    .slice(0, 2);
}

export const Avatar = forwardRef<HTMLDivElement, AvatarProps>(
  ({ className, size, src, alt, fallback, ...props }, ref) => {
    const [imgError, setImgError] = useState(false);

    const displaySrc = src && !imgError ? src : null;
    const fallbackContent = fallback || (alt ? getInitials(alt) : null);

    return (
      <div
        ref={ref}
        className={cn(avatarVariants({ size, className }))}
        {...props}
      >
        {displaySrc ? (
          <img
            src={displaySrc}
            alt={alt || ''}
            className="w-full h-full object-cover"
            onError={() => setImgError(true)}
          />
        ) : fallbackContent ? (
          <span className="font-medium">{fallbackContent}</span>
        ) : (
          <PersonIcon className="w-1/2 h-1/2 text-neutral-muted" />
        )}
      </div>
    );
  }
);
Avatar.displayName = 'Avatar';