import { createContext, useContext, useState, useEffect, type ReactNode } from 'react';
import { Toast, ToastViewport, ToastTitle, ToastDescription, ToastClose } from '@/features/common/components/ui/Toast';
import { Button } from '@/features/common/components/ui/Button';
import { XIcon } from '@/features/common/components/ui/Icon';

export type ToastType = 'success' | 'error' | 'warning' | 'info' | 'rate-limit';

export interface ToastItem {
  id: string;
  type: ToastType;
  title: string;
  description?: string;
  action?: { label: string; onClick: () => void };
  duration?: number;
}

interface ToastContextValue {
  toasts: ToastItem[];
  showToast: (toast: Omit<ToastItem, 'id'>) => void;
  dismissToast: (id: string) => void;
}

const ToastContext = createContext<ToastContextValue | null>(null);

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<ToastItem[]>([]);

  const showToast = (toast: Omit<ToastItem, 'id'>) => {
    const id = crypto.randomUUID();
    setToasts((prev) => [...prev, { ...toast, id }]);
    if (toast.duration !== 0 && toast.type !== 'rate-limit') {
      setTimeout(() => dismissToast(id), toast.duration ?? 5000);
    }
  };

  const dismissToast = (id: string) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  };

  // Escuchar eventos globales de rate limit
  useEffect(() => {
    const handler = (e: CustomEvent) => {
      let seconds = e.detail.seconds;
      showToast({
        type: 'rate-limit',
        title: 'Demasiadas peticiones',
        description: `Espera ${seconds}s antes de reintentar`,
        duration: 0,
      });

      const interval = setInterval(() => {
        seconds -= 1;
        showToast({
          type: 'rate-limit',
          title: 'Demasiadas peticiones',
          description: `Espera ${seconds}s antes de reintentar`,
          duration: 0,
        });
        if (seconds <= 0) clearInterval(interval);
      }, 1000);
    };

    window.addEventListener('rate-limited', handler as EventListener);
    return () => window.removeEventListener('rate-limited', handler as EventListener);
  }, []);

  return (
    <ToastContext.Provider value={{ toasts, showToast, dismissToast }}>
      {children}
      <ToastViewport className="fixed bottom-4 right-4 z-[700] w-[360px] sm:w-[400px]">
        {toasts.map((toast) => (
          <Toast key={toast.id} type={toast.type} onClose={() => dismissToast(toast.id)}>
            <div className="flex items-start gap-3">
              <div className="flex-1">
                <ToastTitle>{toast.title}</ToastTitle>
                {toast.description && <ToastDescription>{toast.description}</ToastDescription>}
                {toast.action && (
                  <Button variant="ghost" size="sm" onClick={toast.action.onClick}>
                    {toast.action.label}
                  </Button>
                )}
              </div>
              <ToastClose>
                <XIcon className="h-5 w-5" />
              </ToastClose>
            </div>
          </Toast>
        ))}
      </ToastViewport>
    </ToastContext.Provider>
  );
}

export function useToast() {
  const ctx = useContext(ToastContext);
  if (!ctx) throw new Error('useToast must be used within ToastProvider');
  return ctx;
}