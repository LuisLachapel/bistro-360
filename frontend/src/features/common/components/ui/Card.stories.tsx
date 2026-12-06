import type { Meta, StoryObj } from '@storybook/react';
import { Card } from './Card';
import { Button } from './Button';

const meta: Meta<typeof Card> = {
  title: 'UI/Card',
  component: Card,
  parameters: {
    layout: 'centered',
    docs: {
      description: {
        component: 'Card base con sombra, borde y fondo blanco. Contenedor genérico para contenido.',
      },
    },
  },
  tags: ['autodocs'],
  argTypes: {
    className: { control: 'text', description: 'Clases Tailwind adicionales' },
  },
};

export default meta;
type Story = StoryObj<typeof Card>;

export const Default: Story = {
  args: {
    children: (
      <div className="space-y-3">
        <h3 className="text-headline-sm font-display">Título de la Card</h3>
        <p className="text-body-md text-neutral-muted">Contenido de ejemplo dentro de la card. Puede contener cualquier elemento.</p>
      </div>
    ),
  },
};

export const WithActions: Story = {
  args: {
    children: (
      <div className="space-y-4">
        <div>
          <h3 className="text-headline-sm font-display">Card con Acciones</h3>
          <p className="text-body-md text-neutral-muted mt-1">Card con botones de acción al pie.</p>
        </div>
        <div className="flex justify-end gap-2 pt-4 border-t border-neutral-border">
          <Button variant="ghost" size="sm">Cancelar</Button>
          <Button variant="primary" size="sm">Confirmar</Button>
        </div>
      </div>
    ),
  },
};

export const WithImage: Story = {
  args: {
    children: (
      <div className="space-y-3">
        <div className="aspect-video bg-neutral-surface-muted rounded-md flex items-center justify-center">
          <span className="text-neutral-muted">Imagen placeholder</span>
        </div>
        <div className="space-y-1">
          <h3 className="text-headline-sm font-display">Título con Imagen</h3>
          <p className="text-body-sm text-neutral-muted">Descripción breve del contenido.</p>
        </div>
        <div className="flex gap-2 pt-2">
          <Button variant="primary" size="sm">Acción Principal</Button>
          <Button variant="outline" size="sm">Secundaria</Button>
        </div>
      </div>
    ),
  },
};

export const Interactive: Story = {
  args: {
    className: 'hover:shadow-elevation-2 transition-shadow cursor-pointer',
    children: (
      <div className="space-y-2">
        <h3 className="text-headline-sm font-display">Card Interactiva</h3>
        <p className="text-body-sm text-neutral-muted">Hover para ver efecto de elevación.</p>
      </div>
    ),
  },
};

export const Grid: Story = {
  render: () => (
    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 w-full max-w-3xl">
      <Card className="p-4">
        <h4 className="text-title font-medium">Card 1</h4>
        <p className="text-body-sm text-neutral-muted mt-1">Contenido de la primera card</p>
      </Card>
      <Card className="p-4">
        <h4 className="text-title font-medium">Card 2</h4>
        <p className="text-body-sm text-neutral-muted mt-1">Contenido de la segunda card</p>
      </Card>
      <Card className="p-4">
        <h4 className="text-title font-medium">Card 3</h4>
        <p className="text-body-sm text-neutral-muted mt-1">Contenido de la tercera card</p>
      </Card>
    </div>
  ),
};