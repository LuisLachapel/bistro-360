import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.tsx'

/**
 * Activa MSW en el navegador solo si VITE_MOCK_API=true
 * (usado en E2E tests y desarrollo sin backend)
 */
async function enableMocking() {
  if (import.meta.env.VITE_MOCK_API !== 'true') return;
  const { worker } = await import('./mocks/browser');
  await worker.start({ onUnhandledRequest: 'bypass' });
}

enableMocking().then(() => {
  createRoot(document.getElementById('root')!).render(
    <StrictMode>
      <App />
    </StrictMode>,
  )
})
