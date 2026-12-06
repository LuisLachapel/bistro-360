import type { Meta, StoryObj } from '@storybook/react';
import { Toast, ToastViewport, ToastTitle, ToastDescription, ToastClose } from './Toast';
import { Button } from './Button';
import { XIcon } from './Icon';

const meta: Meta<typeof Toast> = {
  title: 'UI/Toast',
  component: Toast,
  subcomponents: { ToastViewport, ToastTitle, ToastDescription, ToastClose },
  parameters: {
    layout: 'centered',
    docs: {
      description: {
        component: 'Sistema de notificaciones toast con 5 tipos: success, error, warning, info, rate-limit.',
      },
    },
  },
  tags: ['autodocs'],
  decorators: [
    (Story) => (
      <div className="min-h-[200px]">
        <Story />
      </div>
    ),
  ],
  argTypes: {
    type: {
      control: 'select',
      options: ['success', 'error', 'warning', 'info', 'rate-limit'],
    },
  },
};

export default meta;
type Story = StoryObj<typeof Toast>;

export const Success: Story = {
  args: {
    type: 'success',
    onClose: () => {},
    children: (
      <>
        <ToastTitle>Operación exitosa</ToastTitle>
        <ToastDescription>La reserva se ha creado correctamente.</ToastDescription>
      </>
    ),
  },
};

export const Error: Story = {
  args: {
    type: 'error',
    onClose: () => {},
    children: (
      <>
        <ToastTitle>Error al procesar</ToastTitle>
        <ToastDescription>No se pudo completar la operación. Inténtalo de nuevo.</ToastDescription>
      </>
    ),
  },
};

export const Warning: Story = {
  args: {
    type: 'warning',
    onClose: () => {},
    children: (
      <>
        <ToastTitle>Advertencia</ToastTitle>
        <ToastDescription>La mesa tiene una reserva pendiente en 15 minutos.</ToastDescription>
      </>
    ),
  },
};

export const Info: Story = {
  args: {
    type: 'info',
    onClose: () => {},
    children: (
      <>
        <ToastTitle>Información</ToastTitle>
        <ToastDescription>Nueva versión disponible. Recarga para actualizar.</ToastDescription>
      </>
    ),
  },
};

export const RateLimit: Story = {
  args: {
    type: 'rate-limit',
    onClose: () => {},
    children: (
      <>
        <ToastTitle>Demasiadas peticiones</ToastTitle>
        <ToastDescription>Espera 30s antes de reintentar.</ToastDescription>
      </>
    ),
  },
};

export const WithAction: Story = {
  args: {
    type: 'success',
    onClose: () => {},
    children: (
      <>
        <ToastTitle>Reserva confirmada</ToastTitle>
        <ToastDescription>Tu reserva para 4 personas está lista.</ToastDescription>
        <Button variant="ghost" size="sm" onClick={() => alert('Ver reserva')}>
          Ver reserva
        </Button>
      </>
    ),
  },
};

export const WithCloseButton: Story = {
  args: {
    type: 'info',
    onClose: () => alert('Cerrado'),
    children: (
      <>
        <ToastTitle>Nueva versión</ToastTitle>
        <ToastDescription>Disponible v2.1.0 con mejoras.</ToastDescription>
        <ToastClose>
          <XIcon className="h-5 w-5" />
        </ToastClose>
      </>
    ),
  },
};

export const AllTypes: Story = {
  render: () => (
    <div className="flex flex-col gap-3 w-96">
      <Toast type="success" onClose={() => {}}><ToastTitle>Éxito</ToastTitle><ToastDescription>Operación completada</ToastDescription></Toast>
      <Toast type="error" onClose={() => {}}><ToastTitle>Error</ToastTitle><ToastDescription>Algo falló</ToastDescription></Toast>
      <Toast type="warning" onClose={() => {}}><ToastTitle>Advertencia</ToastTitle><ToastDescription>Cuidado</ToastDescription></Toast>
      <Toast type="info" onClose={() => {}}><ToastTitle>Info</ToastTitle><ToastDescription>Información</ToastDescription></Toast>
      <Toast type="rate-limit" onClose={() => {}}><ToastTitle>Rate Limit</ToastTitle><ToastDescription>Espera un momento</ToastDescription></Toast>
    </div>
  ),
};

export const Viewport: Story = {
  render: () => (
    <ToastViewport>
      <Toast type="success" onClose={() => {}}><ToastTitle>Toast 1</ToastTitle></Toast>
      <Toast type="error" onClose={() => {}}><ToastTitle>Toast 2</ToastTitle></Toast>
      <Toast type="warning" onClose={() => {}}><ToastTitle>Toast 3</ToastTitle></Toast>
    </ToastViewport>
  ),
};