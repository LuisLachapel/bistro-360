import { QueryProvider } from '@/app/providers/QueryProvider';
import { AuthProvider } from '@/app/providers/AuthProvider';
import { ToastProvider } from '@/app/providers/ToastProvider';
import { ErrorBoundary } from '@/app/ErrorBoundary';
import { RouterProvider } from 'react-router-dom';
import { router } from '@/app/routes/router';

function App() {
  return (
    <QueryProvider>
      <AuthProvider>
        <ToastProvider>
          <ErrorBoundary>
            <RouterProvider router={router} />
          </ErrorBoundary>
        </ToastProvider>
      </AuthProvider>
    </QueryProvider>
  );
}

export default App;