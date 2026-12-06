import * as SheetPrimitive from '@radix-ui/react-dialog';
import { cn } from '@/shared/utils/cn';
import { XIcon } from './Icon';
import { type HTMLAttributes, forwardRef } from 'react';

interface SheetProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  side?: 'top' | 'right' | 'bottom' | 'left';
  children: React.ReactNode;
}

const sideStyles = {
  top: 'inset-x-0 top-0 border-b data-[state=open]:animate-slide-down data-[state=closed]:animate-slide-up',
  right: 'inset-y-0 right-0 w-[400px] border-l data-[state=open]:animate-slide-left data-[state=closed]:animate-slide-right sm:max-w-sm',
  bottom: 'inset-x-0 bottom-0 border-t data-[state=open]:animate-slide-up data-[state=closed]:animate-slide-down',
  left: 'inset-y-0 left-0 w-[400px] border-r data-[state=open]:animate-slide-right data-[state=closed]:animate-slide-left sm:max-w-sm',
};

export function Sheet({ open, onOpenChange, side = 'right', children }: SheetProps) {
  return (
    <SheetPrimitive.Root open={open} onOpenChange={onOpenChange}>
      <SheetPrimitive.Portal>
        <SheetPrimitive.Overlay className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm" />
        <SheetPrimitive.Content
          className={cn(
            'fixed z-50 flex flex-col bg-white shadow-elevation-3',
            sideStyles[side]
          )}
        >
          {children}
        </SheetPrimitive.Content>
      </SheetPrimitive.Portal>
    </SheetPrimitive.Root>
  );
}

interface SheetHeaderProps extends HTMLAttributes<HTMLDivElement> {}

export const SheetHeader = forwardRef<HTMLDivElement, SheetHeaderProps>(
  ({ className, ...props }, ref) => (
    <div
      ref={ref}
      className={cn('flex flex-col space-y-1.5 p-6', className)}
      {...props}
    />
  )
);
SheetHeader.displayName = 'SheetHeader';

interface SheetTitleProps extends HTMLAttributes<HTMLHeadingElement> {}

export const SheetTitle = forwardRef<HTMLHeadingElement, SheetTitleProps>(
  ({ className, ...props }, ref) => (
    <h2
      ref={ref}
      className={cn('text-headline-sm font-display text-on-surface', className)}
      {...props}
    />
  )
);
SheetTitle.displayName = 'SheetTitle';

interface SheetDescriptionProps extends HTMLAttributes<HTMLParagraphElement> {}

export const SheetDescription = forwardRef<HTMLParagraphElement, SheetDescriptionProps>(
  ({ className, ...props }, ref) => (
    <p
      ref={ref}
      className={cn('text-body-md text-on-surface-variant', className)}
      {...props}
    />
  )
);
SheetDescription.displayName = 'SheetDescription';

interface SheetContentProps extends HTMLAttributes<HTMLDivElement> {}

export const SheetContent = forwardRef<HTMLDivElement, SheetContentProps>(
  ({ className, ...props }, ref) => (
    <div
      ref={ref}
      className={cn('flex-1 p-6 pt-0 overflow-y-auto', className)}
      {...props}
    />
  )
);
SheetContent.displayName = 'SheetContent';

interface SheetFooterProps extends HTMLAttributes<HTMLDivElement> {}

export const SheetFooter = forwardRef<HTMLDivElement, SheetFooterProps>(
  ({ className, ...props }, ref) => (
    <div
      ref={ref}
      className={cn('flex items-center justify-end gap-2 p-6 pt-0', className)}
      {...props}
    />
  )
);
SheetFooter.displayName = 'SheetFooter';

interface SheetCloseProps extends HTMLAttributes<HTMLButtonElement> {}

export const SheetClose = forwardRef<HTMLButtonElement, SheetCloseProps>(
  ({ className, ...props }, ref) => (
    <SheetPrimitive.Close
      ref={ref}
      className={cn(
        'absolute right-4 top-4 rounded-sm opacity-70 ring-offset-white',
        'hover:opacity-100 focus:outline-none focus:ring-2 focus:ring-primary-container',
        'disabled:pointer-events-none disabled:opacity-50',
        className
      )}
      {...props}
    >
      <XIcon className="h-5 w-5" />
      <span className="sr-only">Cerrar</span>
    </SheetPrimitive.Close>
  )
);
SheetClose.displayName = 'SheetClose';