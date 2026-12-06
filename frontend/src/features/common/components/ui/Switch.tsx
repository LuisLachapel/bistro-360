import * as SwitchPrimitive from '@radix-ui/react-switch';
import { cn } from '@/shared/utils/cn';

interface SwitchProps {
  label?: string;
  checked?: boolean;
  onCheckedChange?: (checked: boolean) => void;
  disabled?: boolean;
  required?: boolean;
  name?: string;
  error?: string | undefined;
}

export function Switch({ label, checked, onCheckedChange, disabled, required, name, error }: SwitchProps) {
  return (
    <div className="flex items-center gap-3">
      <SwitchPrimitive.Root
        checked={checked}
        onCheckedChange={onCheckedChange}
        disabled={disabled}
        required={required}
        name={name}
        className={cn(
          'relative h-6 w-11 flex items-center rounded-full border border-neutral-border',
          'bg-neutral-surface-muted transition-colors duration-200',
          'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary-container',
          'disabled:cursor-not-allowed disabled:opacity-50',
          'data-[state=checked]:bg-primary-container data-[state=checked]:border-primary-container'
        )}
      >
        <SwitchPrimitive.Thumb className={cn(
          'h-5 w-5 rounded-full bg-white shadow-sm transition-transform duration-200',
          'data-[state=checked]:translate-x-full'
        )} />
      </SwitchPrimitive.Root>
      {label && (
        <label className="text-body-md text-on-surface cursor-pointer select-none">
          {label}
        </label>
      )}
      {error && <span className="text-body-sm text-error">{error}</span>}
    </div>
  );
}