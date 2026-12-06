import * as SelectPrimitive from '@radix-ui/react-select';
import { cn } from '@/shared/utils/cn';
import { ChevronRightIcon } from './Icon';

interface SelectProps {
  label?: string;
  error?: string | undefined;
  hint?: string;
  placeholder?: string;
  value?: string;
  onValueChange?: (value: string) => void;
  disabled?: boolean;
  required?: boolean;
  name?: string;
  options: Array<{ value: string; label: string }>;
}

export function Select({
  label,
  error,
  hint,
  placeholder,
  value,
  onValueChange,
  disabled,
  required,
  name,
  options,
}: SelectProps) {
  const errorId = error ? `${name}-error` : undefined;
  const hintId = hint ? `${name}-hint` : undefined;

  return (
    <div className="w-full">
      {label && (
        <label htmlFor={name} className="block text-label-md text-on-surface mb-1.5">
          {label}
        </label>
      )}
      <SelectPrimitive.Root value={value} onValueChange={onValueChange} disabled={disabled} required={required}>
        <SelectPrimitive.Trigger className={cn(
          'w-full h-12 rounded-md bg-white border px-4 text-body-md text-on-surface flex items-center justify-between',
          'placeholder:text-neutral-muted',
          'focus:outline-none focus:ring-2 focus:ring-primary-container focus:border-primary-container',
          'disabled:bg-surface-container-low disabled:cursor-not-allowed',
          error && 'border-error focus:border-error focus:ring-error-container',
          !error && 'border-neutral-border hover:border-outline'
        )}>
          <SelectPrimitive.Value placeholder={placeholder} />
          <SelectPrimitive.Icon>
            <ChevronRightIcon className="h-5 w-5 text-neutral-muted" />
          </SelectPrimitive.Icon>
        </SelectPrimitive.Trigger>
        <SelectPrimitive.Portal>
          <SelectPrimitive.Content className="relative z-50 max-h-96 w-full overflow-hidden rounded-md border border-neutral-border bg-white shadow-elevation-2">
            <SelectPrimitive.Viewport className="p-1">
              {options.map((option) => (
                <SelectPrimitive.Item
                  key={option.value}
                  value={option.value}
                  className="relative flex w-full cursor-default select-none items-center rounded-sm py-1.5 pl-8 pr-2 text-body-md outline-none data-[disabled]:pointer-events-none data-[disabled]:opacity-50 data-[highlighted]:bg-primary-container/10 data-[highlighted]:text-primary"
                >
                  <SelectPrimitive.ItemText>{option.label}</SelectPrimitive.ItemText>
                  <SelectPrimitive.ItemIndicator>
                    <span className="absolute left-2 flex h-3.5 w-3.5 items-center justify-center">
                      <span className="h-2.5 w-2.5 rounded-full bg-primary-container" />
                    </span>
                  </SelectPrimitive.ItemIndicator>
                </SelectPrimitive.Item>
              ))}
            </SelectPrimitive.Viewport>
          </SelectPrimitive.Content>
        </SelectPrimitive.Portal>
      </SelectPrimitive.Root>
      {error && (
        <p id={errorId} className="mt-1.5 text-body-sm text-error" role="alert">
          {error}
        </p>
      )}
      {hint && !error && (
        <p id={hintId} className="mt-1.5 text-body-sm text-on-surface-variant">
          {hint}
        </p>
      )}
    </div>
  );
}