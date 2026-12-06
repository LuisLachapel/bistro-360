import type { Meta, StoryObj } from '@storybook/react';
import { Button } from './Button';

const meta: Meta<typeof Button> = {
  title: 'UI/Button',
  component: Button,
  parameters: {
    layout: 'centered',
    docs: {
      description: {
        component: 'Botón principal con 6 variants × 4 sizes, soporte `asChild`, `loading`, `disabled`.',
      },
    },
  },
  tags: ['autodocs'],
  argTypes: {
    variant: {
      control: 'select',
      options: ['primary', 'accent', 'secondary', 'outline', 'ghost', 'destructive'],
      description: 'Variante visual del botón',
    },
    size: {
      control: 'select',
      options: ['sm', 'md', 'lg', 'icon'],
      description: 'Tamaño del botón',
    },
    loading: {
      control: 'boolean',
      description: 'Estado de carga (deshabilita el botón y muestra spinner)',
    },
    disabled: {
      control: 'boolean',
      description: 'Deshabilita el botón',
    },
    asChild: {
      control: 'boolean',
      description: 'Renderiza como otro elemento (ej: Link de react-router)',
    },
  },
};

export default meta;
type Story = StoryObj<typeof Button>;

export const Primary: Story = {
  args: {
    children: 'Botón Primario',
    variant: 'primary',
  },
};

export const Accent: Story = {
  args: {
    children: 'Botón Acento',
    variant: 'accent',
  },
};

export const Secondary: Story = {
  args: {
    children: 'Botón Secundario',
    variant: 'secondary',
  },
};

export const Outline: Story = {
  args: {
    children: 'Botón Outline',
    variant: 'outline',
  },
};

export const Ghost: Story = {
  args: {
    children: 'Botón Ghost',
    variant: 'ghost',
  },
};

export const Destructive: Story = {
  args: {
    children: 'Botón Destructivo',
    variant: 'destructive',
  },
};

export const Small: Story = {
  args: {
    children: 'Pequeño',
    size: 'sm',
  },
};

export const Medium: Story = {
  args: {
    children: 'Mediano',
    size: 'md',
  },
};

export const Large: Story = {
  args: {
    children: 'Grande',
    size: 'lg',
  },
};

export const IconButton: Story = {
  args: {
    size: 'icon',
    children: '★',
    'aria-label': 'Favorito',
  },
};

export const Loading: Story = {
  args: {
    children: 'Cargando...',
    loading: true,
  },
};

export const Disabled: Story = {
  args: {
    children: 'Deshabilitado',
    disabled: true,
  },
};

export const AsChildLink: Story = {
  args: {
    asChild: true,
    children: <a href="/dashboard">Ir al Dashboard</a>,
    variant: 'primary',
  },
};

export const AllVariants: Story = {
  render: () => (
    <div className="flex flex-wrap gap-4">
      <Button variant="primary">Primary</Button>
      <Button variant="accent">Accent</Button>
      <Button variant="secondary">Secondary</Button>
      <Button variant="outline">Outline</Button>
      <Button variant="ghost">Ghost</Button>
      <Button variant="destructive">Destructive</Button>
    </div>
  ),
};

export const AllSizes: Story = {
  render: () => (
    <div className="flex items-center gap-4">
      <Button size="sm">Small</Button>
      <Button size="md">Medium</Button>
      <Button size="lg">Large</Button>
      <Button size="icon" aria-label="Icon">★</Button>
    </div>
  ),
};

export const AllStates: Story = {
  render: () => (
    <div className="flex flex-wrap gap-4">
      <Button>Default</Button>
      <Button loading>Loading</Button>
      <Button disabled>Disabled</Button>
    </div>
  ),
};