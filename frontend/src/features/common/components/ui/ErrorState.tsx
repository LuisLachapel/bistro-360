import { type HTMLAttributes, forwardRef } from 'react';
import { cn } from '@/shared/utils/cn';
import { Button } from './Button';
import { AlertCircleIcon, LockIcon } from './Icon';

interface ErrorStateProps extends HTMLAttributes<HTMLDivElement> {
  title: string;
  description?: string;
  action?: { label: string; onClick: () => void };
  variant?: 'error' | 'forbidden' | 'not-found' | 'empty';
}

const variantIcons = {
  error: AlertCircleIcon,
  forbidden: LockIcon,
  'not-found': AlertCircleIcon,
  empty: AlertCircleIcon,
};

const variantTitles = {
  error: 'Error',
  forbidden: 'Acceso denegado',
  'not-found': 'No encontrado',
  empty: 'Sin resultados',
};

export const ErrorState = forwardRef<HTMLDivElement, ErrorStateProps>(
  ({ className, title, description, action, variant = 'error', children, ...props }, ref) => {
    const Icon = variantIcons[variant];
    return (
      <div
        ref={ref}
        className={cn(
          'flex flex-col items-center justify-center text-center p-8 min-h-[300px]',
          className
        )}
        {...props}
      >
        {children || (
          <>
            <div className="w-16 h-16 rounded-full bg-error/10 flex items-center justify-center mb-4">
              <Icon className="w-8 h-8 text-error" />
            </div>
            <h2 className="text-headline-sm font-display text-on-surface mb-2">{title || variantTitles[variant]}</h2>
            {description && <p className="text-body-md text-on-surface-variant max-w-md mx-auto mb-6">{description}</p>}
            {action && (
              <Button variant="primary" onClick={action.onClick}>
                {action.label}
              </Button>
            )}
          </>
        )}
      </div>
    );
  }
);
ErrorState.displayName = 'ErrorState';