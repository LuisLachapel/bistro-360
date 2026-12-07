import '@testing-library/jest-dom';
import { cleanup } from '@testing-library/react';
import { afterEach, beforeAll, afterAll, vi } from 'vitest';
import { server } from './msw/node';

// Set timezone for consistent date/time tests
process.env.TZ = 'America/Santo_Domingo';

// Mock IntersectionObserver (no implementado en jsdom)
global.IntersectionObserver = class IntersectionObserver {
  constructor() {}
  observe() {}
  unobserve() {}
  disconnect() {}
};

// Mock ResizeObserver
global.ResizeObserver = class ResizeObserver {
  constructor() {}
  observe() {}
  unobserve() {}
  disconnect() {}
};

// Mock matchMedia
Object.defineProperty(window, 'matchMedia', {
  writable: true,
  value: vi.fn().mockImplementation((query) => ({
    matches: false,
    media: query,
    onchange: null,
    addListener: vi.fn(),
    removeListener: vi.fn(),
    addEventListener: vi.fn(),
    removeEventListener: vi.fn(),
    dispatchEvent: vi.fn(),
  })),
});

// Mock scrollTo
window.scrollTo = vi.fn();

// Mock crypto.randomUUID (si no existe)
if (!global.crypto.randomUUID) {
  global.crypto.randomUUID = () => Math.random().toString(36).substring(2, 15);
}

// Mock localStorage
const localStorageMock = {
  getItem: vi.fn((key: string) => {
    const store = (global as any).__localStorageStore || {};
    return store[key] || null;
  }),
  setItem: vi.fn((key: string, value: string) => {
    const store = (global as any).__localStorageStore || {};
    store[key] = value;
    (global as any).__localStorageStore = store;
  }),
  removeItem: vi.fn((key: string) => {
    const store = (global as any).__localStorageStore || {};
    delete store[key];
    (global as any).__localStorageStore = store;
  }),
  clear: vi.fn(() => {
    (global as any).__localStorageStore = {};
  }),
};

Object.defineProperty(window, 'localStorage', {
  value: localStorageMock,
  writable: true,
});

// Mock sessionStorage
const sessionStorageMock = {
  getItem: vi.fn((key: string) => {
    const store = (global as any).__sessionStorageStore || {};
    return store[key] || null;
  }),
  setItem: vi.fn((key: string, value: string) => {
    const store = (global as any).__sessionStorageStore || {};
    store[key] = value;
    (global as any).__sessionStorageStore = store;
  }),
  removeItem: vi.fn((key: string) => {
    const store = (global as any).__sessionStorageStore || {};
    delete store[key];
    (global as any).__sessionStorageStore = store;
  }),
  clear: vi.fn(() => {
    (global as any).__sessionStorageStore = {};
  }),
};

Object.defineProperty(window, 'sessionStorage', {
  value: sessionStorageMock,
  writable: true,
});

// MSW server lifecycle
beforeAll(() => server.listen({ onUnhandledRequest: 'error' }));
afterEach(() => {
  cleanup();
  server.resetHandlers();
  localStorageMock.clear();
  sessionStorageMock.clear();
  // Limpiar cookies (persisten entre tests en jsdom)
  document.cookie.split(';').forEach((c) => {
    document.cookie = c.replace(/^ +/, '').replace(/=.*/, `=;expires=${new Date().toUTCString()};path=/`);
  });
  vi.clearAllMocks();
});
afterAll(() => server.close());

// Mock console.error para tests (evita ruido)
const originalError = console.error;
beforeAll(() => {
  console.error = (...args: unknown[]) => {
    if (
      typeof args[0] === 'string' &&
      (args[0].includes('Warning: ReactDOM.render is no longer supported') ||
        args[0].includes('act(...)') ||
        args[0].includes('useLayoutEffect does nothing on the server'))
    ) {
      return;
    }
    originalError.call(console, ...args);
  };
});
afterAll(() => {
  console.error = originalError;
});