import type { Meta, StoryObj } from '@storybook/react';
import { Sidebar } from './Sidebar';
import { DashboardIcon, CalendarMonthIcon, TableRestaurantIcon, MenuBookIcon, BarChartIcon, SettingsIcon, ReceiptIcon, GroupIcon, TuneIcon } from './Icon';

const navigationItems = [
  { href: '/admin/dashboard', label: 'Dashboard', icon: <DashboardIcon />, roles: ['ADMIN', 'MANAGER'] },
  { href: '/admin/reservations-planning', label: 'Reservaciones', icon: <CalendarMonthIcon />, roles: ['ADMIN', 'MANAGER', 'HOST'] },
  { href: '/admin/operations-tables', label: 'Operaciones', icon: <TableRestaurantIcon />, roles: ['ADMIN', 'MANAGER', 'HOST'] },
  { href: '/admin/menu-recipes', label: 'Menú', icon: <MenuBookIcon />, roles: ['ADMIN', 'MANAGER'] },
  { href: '/admin/reports-sales', label: 'Reportes', icon: <BarChartIcon />, roles: ['ADMIN', 'MANAGER'] },
  { href: '/admin/admin-roles', label: 'Administración', icon: <SettingsIcon />, roles: ['ADMIN'] },
  { href: '/admin/orders', label: 'Comandas', icon: <ReceiptIcon />, roles: ['ADMIN', 'MANAGER'] },
  { href: '/admin/clients', label: 'Clientes', icon: <GroupIcon />, roles: ['ADMIN', 'MANAGER'] },
  { href: '/admin/settings', label: 'Configuración', icon: <TuneIcon />, roles: ['ADMIN', 'MANAGER'] },
];

const meta: Meta<typeof Sidebar> = {
  title: 'Layout/Sidebar',
  component: Sidebar,
  parameters: {
    layout: 'centered',
    docs: {
      description: {
        component: 'Sidebar lateral (260px) para panel admin con navegación jerárquica, badges y estado activo.',
      },
    },
  },
  tags: ['autodocs'],
  decorators: [
    (Story) => (
      <div className="flex min-h-[400px] w-[400px]">
        <Story />
      </div>
    ),
  ],
  argTypes: {
    activeHref: { control: 'text', description: 'Href del item activo' },
    items: { control: 'object', description: 'Array de items de navegación' },
  },
};

export default meta;
type Story = StoryObj<typeof Sidebar>;

export const Admin: Story = {
  args: {
    items: navigationItems,
    activeHref: '/admin/dashboard',
    onNavigate: (href) => console.log('Navigate to:', href),
  },
};

export const AdminReservationsActive: Story = {
  args: {
    items: navigationItems,
    activeHref: '/admin/reservations-planning',
    onNavigate: (href) => console.log('Navigate to:', href),
  },
};

export const AdminWithBadges: Story = {
  args: {
    items: [
      { href: '/admin/dashboard', label: 'Dashboard', icon: '📊', badge: 0 },
      { href: '/admin/reservations-planning', label: 'Reservaciones', icon: '📅', badge: 5 },
      { href: '/admin/operations-tables', label: 'Operaciones', icon: '🪑', badge: 3 },
      { href: '/admin/menu-recipes', label: 'Menú', icon: '📖', badge: 0 },
      { href: '/admin/reports-sales', label: 'Reportes', icon: '📊', badge: 0 },
      { href: '/admin/admin-roles', label: 'Administración', icon: '⚙️', badge: 2 },
      { href: '/admin/orders', label: 'Comandas', icon: '📋', badge: 8 },
      { href: '/admin/clients', label: 'Clientes', icon: '👥', badge: 0 },
      { href: '/admin/settings', label: 'Configuración', icon: '⚙️', badge: 0 },
    ],
    activeHref: '/admin/orders',
    onNavigate: (href) => console.log('Navigate to:', href),
  },
};

export const Minimal: Story = {
  args: {
    items: [
      { href: '/admin/dashboard', label: 'Dashboard', icon: '📊' },
      { href: '/admin/settings', label: 'Configuración', icon: '⚙️' },
    ],
    activeHref: '/admin/dashboard',
    onNavigate: (href) => console.log('Navigate to:', href),
  },
};

export const WithLongLabels: Story = {
  args: {
    items: [
      { href: '/admin/dashboard', label: 'Dashboard Principal del Sistema', icon: '📊' },
      { href: '/admin/reservations', label: 'Gestión Completa de Reservaciones', icon: '📅' },
      { href: '/admin/operations', label: 'Operaciones y Mesas en Tiempo Real', icon: '🪑' },
    ],
    activeHref: '/admin/operations',
    onNavigate: (href) => console.log('Navigate to:', href),
  },
};