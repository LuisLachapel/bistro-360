import type { Meta, StoryObj } from '@storybook/react';
import { Badge } from './Badge';

const meta: Meta<typeof Badge> = {
  title: 'UI/Badge',
  component: Badge,
  parameters: {
    layout: 'centered',
    docs: {
      description: {
        component: 'Badge con 7 variants × 3 sizes. Para etiquetas, estados y contadores.',
      },
    },
  },
  tags: ['autodocs'],
  argTypes: {
    variant: {
      control: 'select',
      options: ['primary', 'secondary', 'success', 'warning', 'error', 'info', 'neutral'],
    },
    size: {
      control: 'select',
      options: ['sm', 'md', 'lg'],
    },
  },
};

export default meta;
type Story = StoryObj<typeof Badge>;

export const Primary: Story = { args: { children: 'Primario', variant: 'primary' } };
export const Secondary: Story = { args: { children: 'Secundario', variant: 'secondary' } };
export const Success: Story = { args: { children: 'Éxito', variant: 'success' } };
export const Warning: Story = { args: { children: 'Advertencia', variant: 'warning' } };
export const Error: Story = { args: { children: 'Error', variant: 'error' } };
export const Info: Story = { args: { children: 'Info', variant: 'info' } };
export const Neutral: Story = { args: { children: 'Neutral', variant: 'neutral' } };

export const Small: Story = { args: { children: 'Pequeño', size: 'sm' } };
export const Medium: Story = { args: { children: 'Mediano', size: 'md' } };
export const Large: Story = { args: { children: 'Grande', size: 'lg' } };

export const AllVariants: Story = {
  render: () => (
    <div className="flex flex-wrap gap-2">
      {['primary', 'secondary', 'success', 'warning', 'error', 'info', 'neutral'].map((v) => (
        <Badge key={v} variant={v as any}>{v}</Badge>
      ))}
    </div>
  ),
};

export const AllSizes: Story = {
  render: () => (
    <div className="flex items-center gap-4">
      <Badge size="sm">Small</Badge>
      <Badge size="md">Medium</Badge>
      <Badge size="lg">Large</Badge>
    </div>
  ),
};

export const AsCounter: Story = {
  args: { children: '99+', variant: 'error', size: 'sm' },
};