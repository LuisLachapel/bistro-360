import { setupWorker } from 'msw/browser';
import { handlers } from './handlers';

/**
 * MSW browser worker - activo solo cuando VITE_MOCK_API=true
 * (usado en E2E tests y desarrollo sin backend)
 */
export const worker = setupWorker(...handlers);