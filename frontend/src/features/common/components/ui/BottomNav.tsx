import { type HTMLAttributes, forwardRef } from 'react';
import { cn } from '@/shared/utils/cn';
import { HomeIcon, MenuBookIcon, CalendarMonthIcon, TableRestaurantIcon, ReceiptIcon, DashboardIcon, BarChartIcon, SettingsIcon } from './Icon';

interface BottomNavItem {
  id: string;
  label: string;
  icon: React.ReactNode;
  badge?: number;
}

interface BottomNavProps extends HTMLAttributes<HTMLDivElement> {
  items: BottomNavItem[];
  activeTab: string;
  onTabChange: (tab: string) => void;
}

export const BottomNav = forwardRef<HTMLDivElement, BottomNavProps>(
  ({ className, items, activeTab, onTabChange, ...props }, ref) => (
    <nav
      ref={ref}
      className={cn(
        'fixed bottom-0 left-0 right-0 bg-white border-t border-neutral-border safe-area-bottom',
        'flex justify-around items-center py-2',
        className
      )}
      {...props}
    >
      {items.map((item) => {
        const isActive = activeTab === item.id;
        return (
          <button
            key={item.id}
            onClick={() => onTabChange(item.id)}
            className={cn(
              'flex flex-col items-center gap-1 px-3 py-1.5 rounded-full transition-colors',
              isActive
                ? 'text-primary'
                : 'text-neutral-muted hover:text-on-surface'
            )}
            aria-current={isActive ? 'page' : undefined}
          >
            <span className="text-[22px]">{item.icon}</span>
            <span className="text-label-sm">{item.label}</span>
            {item.badge && item.badge > 0 && (
              <span className="absolute -top-1 -right-1 min-w-[18px] h-5 bg-accent-terracotta text-white text-[10px] font-medium rounded-full flex items-center justify-center px-1.5">
                {item.badge > 99 ? '99+' : item.badge}
              </span>
            )}
          </button>
        );
      })}
    </nav>
  )
);
BottomNav.displayName = 'BottomNav';

// Default items for client
export const clientBottomNavItems = [
  { id: 'home', label: 'Inicio', icon: <HomeIcon /> },
  { id: 'menu', label: 'Menú', icon: <MenuBookIcon /> },
  { id: 'reservations', label: 'Reservas', icon: <CalendarMonthIcon /> },
];

// Default items for staff
export const staffBottomNavItems = [
  { id: 'tables', label: 'Mesas', icon: <TableRestaurantIcon /> },
  { id: 'orders', label: 'Comandas', icon: <ReceiptIcon /> },
  { id: 'reservations', label: 'Reservas', icon: <CalendarMonthIcon /> },
  { id: 'menu', label: 'Menú', icon: <MenuBookIcon /> },
];

// Default items for admin (if needed)
export const adminBottomNavItems = [
  { id: 'dashboard', label: 'Dashboard', icon: <DashboardIcon /> },
  { id: 'reports', label: 'Reportes', icon: <BarChartIcon /> },
  { id: 'settings', label: 'Config', icon: <SettingsIcon /> },
];