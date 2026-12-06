import type { Meta, StoryObj } from '@storybook/react';
import { ErrorState } from './ErrorState';
import { Button } from './Button';

const meta: Meta<typeof ErrorState> = {
  title: 'UI/ErrorState',
  component: ErrorState,
  parameters: {
    layout: 'centered',
    docs: {
      description: {
        component: 'Estados de error, vacío, prohibido y no encontrado con acción opcional.',
      },
    },
  },
  tags: ['autodocs'],
  argTypes: {
    variant: {
      control: 'select',
      options: ['error', 'forbidden', 'not-found', 'empty'],
      description: 'Variante visual del estado',
    },
    title: { control: 'text', description: 'Título personalizado' },
    description: { control: 'text', description: 'Descripción del estado' },
    action: {
      control: 'object',
      description: 'Acción principal: { label, onClick }',
    },
  },
};

export default meta;
type Story = StoryObj<typeof ErrorState>;

export const DefaultError: Story = {
  args: {
    variant: 'error',
    title: 'Error inesperado',
    description: 'Algo salió mal. Por favor, recarga la página.',
    action: { label: 'Recargar', onClick: () => window.location.reload() },
  },
};

export const Forbidden: Story = {
  args: {
    variant: 'forbidden',
    title: 'Acceso denegado',
    description: 'No tienes permisos para acceder a esta sección.',
    action: { label: 'Volver al inicio', onClick: () => window.location.href = '/' },
  },
};

export const NotFound: Story = {
  args: {
    variant: 'not-found',
    title: 'Página no encontrada',
    description: 'La página que buscas no existe o ha sido movida.',
    action: { label: 'Ir al dashboard', onClick: () => window.location.href = '/admin/dashboard' },
  },
};

export const Empty: Story = {
  args: {
    variant: 'empty',
    title: 'Sin resultados',
    description: 'No se encontraron elementos que coincidan con tu búsqueda.',
    action: { label: 'Limpiar filtros', onClick: () => console.log('Clear filters') },
  },
};

export const CustomTitle: Story = {
  args: {
    variant: 'error',
    title: 'No se pudo guardar',
    description: 'Hubo un problema al guardar los cambios. Verifica tu conexión e inténtalo de nuevo.',
    action: { label: 'Reintentar', onClick: () => console.log('Retry') },
  },
};

export const WithoutAction: Story = {
  args: {
    variant: 'not-found',
    title: 'Reserva no encontrada',
    description: 'No existe ninguna reserva con el código proporcionado.',
  },
};

export const AllVariants: Story = {
  render: () => (
    <div className="grid grid-cols-1 md:grid-cols-2 gap-6 max-w-3xl">
      <ErrorState variant="error" title="Error" description="Algo salió mal" action={{ label: 'Reintentar', onClick: () => {} }} />
      <ErrorState variant="forbidden" title="Prohibido" description="Sin permisos" action={{ label: 'Volver', onClick: () => {} }} />
      <ErrorState variant="not-found" title="No encontrado" description="No existe" action={{ label: 'Buscar', onClick: () => {} }} />
      <ErrorState variant="empty" title="Vacío" description="Sin resultados" action={{ label: 'Filtrar', onClick: () => {} }} />
    </div>
  ),
};

export const WithCustomContent: Story = {
  args: {
    variant: 'empty',
    children: (
      <div className="space-y-4">
        <div className="w-24 h-24 mx-auto rounded-full bg-primary/10 flex items-center justify-center">
          <span className="text-3xl">🍽️</span>
        </div>
        <div>
          <h3 className="text-headline-sm font-display">No hay reservas</h3>
          <p className="text-body-sm text-neutral-muted mt-1">Aún no tienes reservas para hoy.</p>
        </div>
        <Button variant="primary">Crear primera reserva</Button>
      </div>
    ),
  },
};