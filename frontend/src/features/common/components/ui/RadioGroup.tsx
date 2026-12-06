import * as RadioGroupPrimitive from '@radix-ui/react-radio-group';
import { cn } from '@/shared/utils/cn';

interface RadioGroupOption {
  value: string;
  label: string;
  disabled?: boolean;
}

interface RadioGroupProps {
  label?: string;
  options: RadioGroupOption[];
  value?: string;
  onValueChange?: (value: string) => void;
  disabled?: boolean;
  required?: boolean;
  name?: string;
  direction?: 'horizontal' | 'vertical';
  error?: string | undefined;
}

export function RadioGroup({
  label,
  options,
  value,
  onValueChange,
  disabled,
  required,
  name,
  direction = 'vertical',
  error,
}: RadioGroupProps) {
  return (
    <div className="w-full">
      {label && (
        <label className="block text-label-md text-on-surface mb-2">
          {label}
        </label>
      )}
      <RadioGroupPrimitive.Root
        value={value}
        onValueChange={onValueChange}
        disabled={disabled}
        required={required}
        name={name}
        className={cn(
          direction === 'horizontal' ? 'flex gap-6' : 'space-y-3'
        )}
      >
        {options.map((option) => (
          <div key={option.value} className="flex items-center gap-2">
            <RadioGroupPrimitive.Item
              value={option.value}
              disabled={option.disabled || disabled}
              className={cn(
                'h-5 w-5 rounded-full border-neutral-border text-primary-container',
                'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary-container',
                'disabled:cursor-not-allowed disabled:opacity-50',
                'data-[state=checked]:border-primary-container data-[state=checked]:bg-transparent'
              )}
            >
              <RadioGroupPrimitive.Indicator className="flex items-center justify-center">
                <span className="h-2.5 w-2.5 rounded-full bg-primary-container" />
              </RadioGroupPrimitive.Indicator>
            </RadioGroupPrimitive.Item>
            <label className="text-body-md text-on-surface cursor-pointer select-none">
              {option.label}
            </label>
          </div>
        ))}
      </RadioGroupPrimitive.Root>
      {error && <p className="mt-1.5 text-body-sm text-error" role="alert">{error}</p>}
    </div>
  );
}