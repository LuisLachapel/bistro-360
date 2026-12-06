import type { Meta, StoryObj } from '@storybook/react';
import { TopBar } from './TopBar';
import { Button } from './Button';

const meta: Meta<typeof TopBar> = {
  title: 'Layout/TopBar',
  component: TopBar,
  parameters: {
    layout: 'centered',
    docs: {
      description: {
        component: 'Barra superior fija con título, subtítulo, usuario, filtros y logout.',
      },
    },
  },
  tags: ['autodocs'],
  decorators: [
    (Story) => (
      <div className="min-h-[100px]">
        <Story />
      </div>
    ),
  ],
  argTypes: {
    title: { control: 'text' },
    subtitle: { control: 'text' },
    onMenuClick: { action: 'menuClick' },
    onFilterClick: { action: 'filterClick' },
    onLogout: { action: 'logout' },
  },
};

export default meta;
type Story = StoryObj<typeof TopBar>;

export const Admin: Story = {
  args: {
    title: 'Bistro 360',
    subtitle: 'Panel de Administración',
    user: { name: 'Admin User', roles: ['ADMIN'] },
    onMenuClick: () => console.log('Menu'),
    onFilterClick: () => console.log('Filter'),
    onLogout: () => console.log('Logout'),
  },
};

export const Staff: Story = {
  args: {
    title: 'Bistro 360',
    subtitle: 'TURNO CENA • EN VIVO',
    user: { name: 'Juan Pérez', roles: ['WAITER'] },
    onFilterClick: () => console.log('Filter'),
    onLogout: () => console.log('Logout'),
  },
};

export const Client: Story = {
  args: {
    title: 'Bistro 360',
    subtitle: 'Bienvenido',
    user: { name: 'Juan Cliente', roles: [] },
    onMenuClick: () => console.log('Menu'),
    onLogout: () => console.log('Logout'),
  },
};

export const WithFilters: Story = {
  args: {
    title: 'Reportes',
    subtitle: 'Ventas del mes',
    user: { name: 'Admin', roles: ['ADMIN'] },
    onFilterClick: () => console.log('Open filters'),
    onLogout: () => console.log('Logout'),
  },
};

export const WithoutUser: Story = {
  args: {
    title: 'Bistro 360',
    subtitle: 'Iniciar sesión para continuar',
    onMenuClick: () => console.log('Menu'),
  },
};

export const Compact: Story = {
  args: {
    title: 'Bistro 360',
    user: { name: 'Usuario', roles: ['ADMIN'] },
    onLogout: () => console.log('Logout'),
  },
};