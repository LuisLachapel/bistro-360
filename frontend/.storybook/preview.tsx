import { definePreview } from '@storybook/react-vite';
import React from 'react';
import { QueryProvider } from '@/app/providers/QueryProvider';
import { AuthProvider } from '@/app/providers/AuthProvider';
import { ToastProvider } from '@/app/providers/ToastProvider';
import { ErrorBoundary } from '@/app/ErrorBoundary';
import '@/shared/styles/tokens.css';

const providers = [
  QueryProvider,
  AuthProvider,
  ToastProvider,
  ErrorBoundary,
];

export default definePreview({
  addons: [],
  decorators: [
    (Story) => (
      providers.reduce(
        (acc, Provider) => <Provider>{acc}</Provider>,
        <Story />
      )
    ),
  ],
  parameters: {
    controls: {
      matchers: {
        color: /(background|color)$/i,
        date: /Date$/i,
      },
    },
    backgrounds: {
      default: 'cream',
      values: [
        { name: 'cream', value: '#FDF8F3' },
        { name: 'white', value: '#FFFFFF' },
        { name: 'dark', value: '#1A1A2E' },
      ],
    },
    viewport: {
      viewports: {
        mobile: { name: 'Mobile', styles: { width: '390px', height: '844px' } },
        desktop: { name: 'Desktop', styles: { width: '1280px', height: '720px' } },
      },
    },
    a11y: {
      config: {
        rules: [{ id: 'color-contrast', enabled: true }],
      },
    },
  },
  globalTypes: {
    theme: {
      description: 'Global theme for components',
      defaultValue: 'light',
      toolbar: {
        title: 'Theme',
        icon: 'circlehollow',
        items: ['light', 'dark'],
        dynamicTitle: true,
      },
    },
  },
});