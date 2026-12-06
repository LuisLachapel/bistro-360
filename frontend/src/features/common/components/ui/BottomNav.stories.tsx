import type { Meta, StoryObj } from '@storybook/react';
import { BottomNav, clientBottomNavItems, staffBottomNavItems, adminBottomNavItems } from './BottomNav';

const meta: Meta<typeof BottomNav> = {
  title: 'Layout/BottomNav',
  component: BottomNav,
  parameters: {
    layout: 'centered',
    docs: {
      description: {
        component: 'Navegación inferior fija (mobile) con 3-4 tabs. Incluye badges de notificación.',
      },
    },
  },
  tags: ['autodocs'],
  decorators: [
    (Story) => (
      <div className="relative min-h-[100px] pb-20">
        <Story />
      </div>
    ),
  ],
  argTypes: {
    activeTab: { control: 'text', description: 'Tab activo por ID' },
    items: { control: 'object', description: 'Array de items de navegación' },
  },
};

export default meta;
type Story = StoryObj<typeof BottomNav>;

export const Client: Story = {
  args: {
    items: clientBottomNavItems,
    activeTab: 'home',
    onTabChange: (tab) => console.log('Tab changed:', tab),
  },
};

export const ClientMenuActive: Story = {
  args: {
    items: clientBottomNavItems,
    activeTab: 'menu',
    onTabChange: (tab) => console.log('Tab changed:', tab),
  },
};

export const ClientReservationsActive: Story = {
  args: {
    items: clientBottomNavItems,
    activeTab: 'reservations',
    onTabChange: (tab) => console.log('Tab changed:', tab),
  },
};

export const Staff: Story = {
  args: {
    items: staffBottomNavItems,
    activeTab: 'tables',
    onTabChange: (tab) => console.log('Tab changed:', tab),
  },
};

export const StaffWithBadge: Story = {
  args: {
    items: [
      { id: 'tables', label: 'Mesas', icon: '🪑', badge: 3 },
      { id: 'orders', label: 'Comandas', icon: '📋', badge: 5 },
      { id: 'reservations', label: 'Reservas', icon: '📅', badge: 0 },
      { id: 'menu', label: 'Menú', icon: '📖', badge: 0 },
    ],
    activeTab: 'orders',
    onTabChange: (tab) => console.log('Tab changed:', tab),
  },
};

export const Admin: Story = {
  args: {
    items: adminBottomNavItems,
    activeTab: 'dashboard',
    onTabChange: (tab) => console.log('Tab changed:', tab),
  },
};

export const AllVariants: Story = {
  render: () => (
    <div className="flex flex-col gap-8">
      <div>
        <h4 className="text-sm font-medium mb-2">Cliente</h4>
        <BottomNav items={clientBottomNavItems} activeTab="home" onTabChange={() => {}} />
      </div>
      <div>
        <h4 className="text-sm font-medium mb-2">Staff</h4>
        <BottomNav items={staffBottomNavItems} activeTab="tables" onTabChange={() => {}} />
      </div>
      <div>
        <h4 className="text-sm font-medium mb-2">Admin</h4>
        <BottomNav items={adminBottomNavItems} activeTab="dashboard" onTabChange={() => {}} />
      </div>
    </div>
  ),
};