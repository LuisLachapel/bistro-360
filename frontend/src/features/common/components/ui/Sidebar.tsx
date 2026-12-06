import { type HTMLAttributes, forwardRef } from 'react';
import { cn } from '@/shared/utils/cn';
import { ChevronRightIcon } from './Icon';

interface SidebarItem {
  href: string;
  label: string;
  icon: React.ReactNode;
  badge?: number;
  roles?: string[];
}

interface SidebarProps extends HTMLAttributes<HTMLDivElement> {
  items: SidebarItem[];
  activeHref: string;
  onNavigate: (href: string) => void;
}

export const Sidebar = forwardRef<HTMLDivElement, SidebarProps>(
  ({ className, items, activeHref, onNavigate, ...props }, ref) => (
    <aside
      ref={ref}
      className={cn(
        'w-64 flex flex-col bg-white border-r border-neutral-border safe-area-left',
        'flex-shrink-0',
        className
      )}
      {...props}
    >
      <div className="p-4 border-b border-neutral-border">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-full bg-primary-container flex items-center justify-center">
            <span className="text-white font-bold text-lg">B360</span>
          </div>
          <div>
            <p className="text-title font-display text-primary">Bistro 360</p>
            <p className="text-body-sm text-neutral-muted">Admin Panel</p>
          </div>
        </div>
      </div>
      <nav className="flex-1 p-3 space-y-1 overflow-y-auto">
        {items.map((item) => {
          const isActive = activeHref === item.href;
          return (
            <button
              key={item.href}
              onClick={() => onNavigate(item.href)}
              className={cn(
                'w-full flex items-center gap-3 px-3 py-2.5 rounded-lg transition-colors text-left',
                isActive
                  ? 'bg-neutral-surface-muted text-primary'
                  : 'text-neutral-muted hover:bg-surface-container-low hover:text-on-surface'
              )}
            >
              <span className="text-[22px] flex-shrink-0">{item.icon}</span>
              <span className="flex-1 text-label-lg font-medium truncate">{item.label}</span>
              {item.badge && item.badge > 0 && (
                <span className="flex-shrink-0 min-w-[20px] h-5 bg-primary-container text-on-primary-container text-[11px] font-medium rounded-full flex items-center justify-center px-2">
                  {item.badge > 99 ? '99+' : item.badge}
                </span>
              )}
              {isActive && <ChevronRightIcon className="text-primary flex-shrink-0" />}
            </button>
          );
        })}
      </nav>
      <div className="p-3 border-t border-neutral-border">
        <p className="text-body-sm text-neutral-muted text-center">v1.0.0</p>
      </div>
    </aside>
  )
);
Sidebar.displayName = 'Sidebar';