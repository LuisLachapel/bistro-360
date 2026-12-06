import { defineMain } from '@storybook/react-vite/node';
import type { StorybookConfig } from '@storybook/react-vite';
import path from 'path';

const reactPath = path.dirname(require.resolve('@storybook/react/package.json'));

const config: StorybookConfig = {
  stories: [
    '../src/features/**/*.stories.@(js|jsx|mjs|ts|tsx)',
    '../src/app/**/*.stories.@(js|jsx|mjs|ts|tsx)',
    '../src/shared/**/*.stories.@(js|jsx|mjs|ts|tsx)',
  ],
  addons: [
    '@storybook/addon-a11y',
    '@storybook/addon-docs',
  ],
  framework: {
    name: '@storybook/react-vite',
    options: {},
  },
  docs: {
    autodocs: 'tag',
  },
  viteFinal: async (config) => {
    return {
      ...config,
      resolve: {
        ...config.resolve,
        alias: {
          ...config.resolve?.alias,
          '@': path.resolve(__dirname, '../src'),
          '@storybook/react/dist/entry-preview.mjs': path.join(require.resolve('@storybook/react/package.json'), '../dist/entry-preview.mjs'),
          '@storybook/react/dist/entry-preview-docs.mjs': path.join(require.resolve('@storybook/react/package.json'), '../dist/entry-preview-docs.mjs'),
        },
      },
    };
  },
};

export default config;