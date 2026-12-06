import * as CheckboxPrimitive from '@radix-ui/react-checkbox';
import { cn } from '@/shared/utils/cn';
import { CheckIcon } from './Icon';

interface CheckboxProps {
  label?: string;
  checked?: boolean;
  onCheckedChange?: (checked: boolean) => void;
  disabled?: boolean;
  required?: boolean;
  name?: string;
  value?: string;
  error?: string | undefined;
}

export function Checkbox({ label, checked, onCheckedChange, disabled, required, name, value, error }: CheckboxProps) {
  return (
    <div className="flex items-start gap-3">
      <CheckboxPrimitive.Root
        checked={checked}
        onCheckedChange={onCheckedChange}
        disabled={disabled}
        required={required}
        name={name}
        value={value}
        className={cn(
          'h-5 w-5 rounded border-neutral-border text-primary-container',
          'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary-container',
          'disabled:cursor-not-allowed disabled:opacity-50',
          'data-[state=checked]:bg-primary-container data-[state=checked]:border-primary-container'
        )}
      >
        <CheckboxPrimitive.Indicator className="flex items-center justify-center text-white">
          <CheckIcon className="h-4 w-4" />
        </CheckboxPrimitive.Indicator>
      </CheckboxPrimitive.Root>
      {label && (
        <label className="text-body-md text-on-surface cursor-pointer select-none">
          {label}
        </label>
      )}
      {error && <span className="text-body-sm text-error">{error}</span>}
    </div>
  );
}