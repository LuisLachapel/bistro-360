import { cn } from '@/shared/utils/cn';
import { Badge } from './Badge';

type Role = 'ADMIN' | 'MANAGER' | 'HOST' | 'WAITER';

const roleConfig: Record<Role, { label: string; variant: 'primary' | 'secondary' | 'success' | 'warning' | 'error' | 'info' | 'neutral' }> = {
  ADMIN: { label: 'Administrador', variant: 'error' },
  MANAGER: { label: 'Gerente', variant: 'warning' },
  HOST: { label: 'Anfitrión', variant: 'success' },
  WAITER: { label: 'Mesero', variant: 'primary' },
};

interface RoleBadgeProps {
  role: Role;
  size?: 'sm' | 'md' | 'lg';
  className?: string;
}

export function RoleBadge({ role, size = 'md', className }: RoleBadgeProps) {
  const config = roleConfig[role];

  return (
    <Badge variant={config.variant} size={size} className={className}>
      {config.label}
    </Badge>
  );
}

export function RoleSelector({
  value,
  onChange,
  disabled,
  className,
}: {
  value: Role;
  onChange: (role: Role) => void;
  disabled?: boolean;
  className?: string;
}) {
  return (
    <select
      value={value}
      onChange={(e) => onChange(e.target.value as Role)}
      disabled={disabled}
      className={cn(
        'rounded-md border border-neutral-border bg-white px-3 py-2 text-body-md text-on-surface',
        'focus:outline-none focus:ring-2 focus:ring-primary-container focus:border-primary-container',
        'disabled:bg-surface-container-low disabled:cursor-not-allowed',
        className
      )}
    >
      {(Object.keys(roleConfig) as Role[]).map((role) => (
        <option key={role} value={role}>
          {roleConfig[role].label}
        </option>
      ))}
    </select>
  );
}