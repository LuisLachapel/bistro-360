import { type HTMLAttributes, forwardRef } from 'react';
import { cn } from '@/shared/utils/cn';
import { XIcon } from './Icon';

interface ToastProps extends HTMLAttributes<HTMLDivElement> {
  type: 'success' | 'error' | 'warning' | 'info' | 'rate-limit';
  onClose: () => void;
}

const typeStyles = {
  success: 'bg-primary-fixed-dim border-primary-fixed text-on-primary-fixed',
  error: 'bg-error-container border-error text-on-error-container',
  warning: 'bg-warning/10 border-warning text-warning',
  info: 'bg-info/10 border-info text-info',
  'rate-limit': 'bg-warning/10 border-warning text-warning',
};

export const Toast = forwardRef<HTMLDivElement, ToastProps>(
  ({ className, type, onClose, children, ...props }, ref) => (
    <div
      ref={ref}
      className={cn(
        'flex items-start gap-3 p-4 rounded-lg border shadow-elevation-2 animate-in slide-in-from-right',
        typeStyles[type],
        className
      )}
      {...props}
    >
      <div className="flex-1">{children}</div>
      <button
        onClick={onClose}
        className="flex-shrink-0 p-1 rounded hover:bg-black/10 transition-colors"
        aria-label="Cerrar"
      >
        <XIcon className="h-5 w-5" />
      </button>
    </div>
  )
);
Toast.displayName = 'Toast';

export const ToastViewport = forwardRef<HTMLDivElement, HTMLAttributes<HTMLDivElement>>(
  ({ className, ...props }, ref) => (
    <div
      ref={ref}
      className={cn('fixed bottom-4 right-4 z-[700] w-[360px] sm:w-[400px] flex flex-col gap-2', className)}
      {...props}
    />
  )
);
ToastViewport.displayName = 'ToastViewport';

export const ToastTitle = forwardRef<HTMLParagraphElement, HTMLAttributes<HTMLParagraphElement>>(
  ({ className, ...props }, ref) => (
    <p ref={ref} className={cn('font-medium text-title', className)} {...props} />
  )
);
ToastTitle.displayName = 'ToastTitle';

export const ToastDescription = forwardRef<HTMLParagraphElement, HTMLAttributes<HTMLParagraphElement>>(
  ({ className, ...props }, ref) => (
    <p ref={ref} className={cn('text-body-sm mt-1', className)} {...props} />
  )
);
ToastDescription.displayName = 'ToastDescription';

interface ToastCloseProps extends HTMLAttributes<HTMLButtonElement> {
  children?: React.ReactNode;
}

export const ToastClose = forwardRef<HTMLButtonElement, ToastCloseProps>(
  ({ className, children, ...props }, ref) => (
    <button
      ref={ref}
      className={cn('flex-shrink-0 p-1 rounded hover:bg-black/10 transition-colors', className)}
      {...props}
    >
      {children}
    </button>
  )
);
ToastClose.displayName = 'ToastClose';