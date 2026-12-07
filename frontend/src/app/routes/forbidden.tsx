import { Link } from 'react-router-dom';
import { Button } from '@/features/common/components/ui';

export function Forbidden() {
  return (
    <div className="min-h-screen flex items-center justify-center bg-neutral-cream p-4">
      <div className="w-full max-w-md text-center">
        <div className="mb-6">
          <svg
            className="mx-auto h-16 w-16 text-error"
            fill="none"
            viewBox="0 0 24 24"
            stroke="currentColor"
            aria-hidden="true"
          >
            <path
              strokeLinecap="round"
              strokeLinejoin="round"
              strokeWidth={2}
              d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z"
            />
          </svg>
        </div>

        <h1 className="text-display font-display text-error mb-4">Acceso Denegado</h1>
        <p className="text-body-md text-neutral-muted mb-8">
          No tienes permisos para acceder a esta página.
          <br />
          Contacta a tu administrador si crees que es un error.
        </p>

        <div className="flex flex-col sm:flex-row gap-3 justify-center">
          <Button
            variant="primary"
            asChild
          >
            <Link to="/auth/login">Iniciar Sesión</Link>
          </Button>
          <Button
            variant="secondary"
            asChild
          >
            <Link to="/">Volver al Inicio</Link>
          </Button>
        </div>
      </div>
    </div>
  );
}