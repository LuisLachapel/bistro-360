import { cn } from '@/shared/utils/cn';
import { type HTMLAttributes, forwardRef } from 'react';
import { Button } from './Button';
import { SearchIcon, InboxIcon, FilterIcon, CalendarMonthIcon, TableRestaurantIcon, ReceiptIcon, PersonIcon, SettingsIcon } from './Icon';

interface EmptyStateProps extends HTMLAttributes<HTMLDivElement> {
  variant?: 'default' | 'search' | 'filter' | 'calendar' | 'table' | 'order' | 'user' | 'settings';
  title?: string;
  description?: string;
  action?: { label: string; onClick: () => void };
}

const variantIcons = {
  default: InboxIcon,
  search: SearchIcon,
  filter: FilterIcon,
  calendar: CalendarMonthIcon,
  table: TableRestaurantIcon,
  order: ReceiptIcon,
  user: PersonIcon,
  settings: SettingsIcon,
};

const defaultTitles = {
  default: 'No hay datos',
  search: 'No se encontraron resultados',
  filter: 'No hay coincidencias con los filtros',
  calendar: 'No hay eventos programados',
  table: 'No hay mesas disponibles',
  order: 'No hay comandas',
  user: 'No hay usuarios',
  settings: 'Sin configuraciones',
};

const defaultDescriptions = {
  default: 'No hay información para mostrar',
  search: 'Intenta con otros términos de búsqueda',
  filter: 'Ajusta los filtros para ver resultados',
  calendar: 'Crea un nuevo evento para empezar',
  table: 'Todas las mesas están ocupadas o no existen',
  order: 'Las comandas aparecerán aquí',
  user: 'Invita a tu equipo para empezar',
  settings: 'Configura las opciones del sistema',
};

export const EmptyState = forwardRef<HTMLDivElement, EmptyStateProps>(
  ({ className, variant = 'default', title, description, action, children, ...props }, ref) => {
    const Icon = variantIcons[variant];

    return (
      <div
        ref={ref}
        className={cn('flex flex-col items-center justify-center text-center p-8 min-h-[200px]', className)}
        {...props}
      >
        {children || (
          <>
            <div className="w-16 h-16 rounded-full bg-neutral-surface-muted flex items-center justify-center mb-4">
              <Icon className="w-8 h-8 text-neutral-muted" />
            </div>
            <h3 className="text-headline-sm font-display text-on-surface mb-2">
              {title || defaultTitles[variant]}
            </h3>
            <p className="text-body-md text-on-surface-variant max-w-md mx-auto mb-6">
              {description || defaultDescriptions[variant]}
            </p>
            {action && (
              <Button variant="primary" onClick={action.onClick}>
                {action.label}
              </Button>
            )}
          </>
        )}
      </div>
    )
  }
);
EmptyState.displayName = 'EmptyState';