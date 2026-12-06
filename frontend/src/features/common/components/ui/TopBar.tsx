import { type HTMLAttributes, forwardRef } from 'react';
import { cn } from '@/shared/utils/cn';
import { Button } from './Button';
import { MenuIcon, LogoutIcon, FilterIcon, TuneIcon } from './Icon';

interface TopBarProps extends HTMLAttributes<HTMLDivElement> {
  title: string;
  subtitle?: string;
  user?: { name: string; roles: string[] };
  onMenuClick?: () => void;
  onFilterClick?: () => void;
  onLogout?: () => void;
}

export const TopBar = forwardRef<HTMLDivElement, TopBarProps>(
  ({ className, title, subtitle, user, onMenuClick, onFilterClick, onLogout, ...props }, ref) => (
    <header
      ref={ref}
      className={cn(
        'sticky top-0 z-[300] bg-white border-b border-neutral-border safe-area-top',
        'flex items-center justify-between px-4 py-3',
        className
      )}
      {...props}
    >
      <div className="flex items-center gap-4 flex-1">
        {onMenuClick && (
          <Button variant="ghost" size="icon" onClick={onMenuClick} aria-label="Menú">
            <MenuIcon />
          </Button>
        )}
        <div>
          <h1 className="text-title font-display text-primary">{title}</h1>
          {subtitle && <p className="text-body-sm text-neutral-muted">{subtitle}</p>}
        </div>
      </div>
      <div className="flex items-center gap-2">
        {onFilterClick && (
          <Button variant="ghost" size="sm" onClick={onFilterClick}>
            <FilterIcon /> Filtrar
          </Button>
        )}
        {user && (
          <div className="flex items-center gap-3">
            <span className="text-body-sm text-neutral-muted hidden sm:block">{user.name}</span>
            <Button variant="ghost" size="icon" onClick={onLogout} aria-label="Cerrar sesión">
              <LogoutIcon />
            </Button>
          </div>
        )}
      </div>
    </header>
  )
);
TopBar.displayName = 'TopBar';

// Staff TopBar (simpler)
export function StaffTopBar({ shift, onFilterClick }: { shift?: string; onFilterClick?: () => void }) {
  return (
    <header className="sticky top-0 z-[300] bg-white border-b border-neutral-border safe-area-top">
      <div className="flex items-center justify-between px-4 py-3">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-full bg-primary-container flex items-center justify-center">
            <span className="text-white font-bold text-lg">B360</span>
          </div>
          <div>
            <h1 className="text-title font-display text-primary">Bistro 360</h1>
            {shift && <p className="text-body-sm text-accent-terracotta font-medium">{shift}</p>}
          </div>
        </div>
        <div className="flex items-center gap-2">
          {onFilterClick && (
            <Button variant="outline" size="sm" onClick={onFilterClick}>
              <TuneIcon /> Filtros
            </Button>
          )}
        </div>
      </div>
    </header>
  );
}