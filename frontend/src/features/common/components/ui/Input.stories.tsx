import type { Meta, StoryObj } from '@storybook/react';
import { Input } from './Input';

const meta: Meta<typeof Input> = {
  title: 'UI/Input',
  component: Input,
  parameters: {
    layout: 'centered',
    docs: {
      description: {
        component: 'Input con label, error, hint, leftIcon, rightIcon y estados de validación.',
      },
    },
  },
  tags: ['autodocs'],
  argTypes: {
    label: { control: 'text', description: 'Etiqueta del input' },
    placeholder: { control: 'text', description: 'Texto de placeholder' },
    error: { control: 'text', description: 'Mensaje de error (muestra estado de error)' },
    hint: { control: 'text', description: 'Texto de ayuda (debajo del input)' },
    disabled: { control: 'boolean', description: 'Deshabilita el input' },
    required: { control: 'boolean', description: 'Marca el campo como requerido' },
    type: { control: 'select', options: ['text', 'email', 'password', 'number', 'tel', 'url'], description: 'Tipo de input' },
  },
};

export default meta;
type Story = StoryObj<typeof Input>;

export const Default: Story = {
  args: {
    label: 'Email',
    placeholder: 'usuario@ejemplo.com',
  },
};

export const WithError: Story = {
  args: {
    label: 'Email',
    placeholder: 'usuario@ejemplo.com',
    value: 'invalid-email',
    error: 'Formato de email inválido',
  },
};

export const WithHint: Story = {
  args: {
    label: 'Contraseña',
    type: 'password',
    placeholder: '••••••••',
    hint: 'Mínimo 8 caracteres, una mayúscula y un número',
  },
};

export const WithLeftIcon: Story = {
  args: {
    label: 'Buscar',
    placeholder: 'Buscar...',
    leftIcon: <span>🔍</span>,
  },
};

export const WithRightIcon: Story = {
  args: {
    label: 'Contraseña',
    type: 'password',
    placeholder: '••••••••',
    rightIcon: <span>👁️</span>,
  },
};

export const Disabled: Story = {
  args: {
    label: 'Campo deshabilitado',
    placeholder: 'No editable',
    disabled: true,
  },
};

export const Required: Story = {
  args: {
    label: 'Nombre completo *',
    placeholder: 'Juan Pérez',
    required: true,
  },
};

export const AllStates: Story = {
  render: () => (
    <div className="flex flex-col gap-4 w-80">
      <Input label="Normal" placeholder="Escribe aquí..." />
      <Input label="Con error" value="error" error="Este campo es inválido" />
      <Input label="Con hint" placeholder="Ejemplo" hint="Texto de ayuda" />
      <Input label="Deshabilitado" placeholder="No editable" disabled />
    </div>
  ),
};