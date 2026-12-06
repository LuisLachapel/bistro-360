import { Component, type ErrorInfo, type ReactNode } from 'react';
import { ErrorState } from '@/features/common/components/ui/ErrorState';

interface Props {
  children: ReactNode;
  fallback?: ReactNode;
}

interface State {
  hasError: boolean;
  error: Error | null;
}

export class ErrorBoundary extends Component<Props, State> {
  state: State = { hasError: false, error: null };

  static getDerivedStateFromError(error: Error): State {
    return { hasError: true, error };
  }

  componentDidCatch(error: Error, errorInfo: ErrorInfo) {
    console.error('Uncaught error:', error, errorInfo);
  }

  render() {
    if (this.state.hasError) {
      if (this.props.fallback) return this.props.fallback;
      return (
        <ErrorState
          title="Error inesperado"
          description="Algo salió mal. Por favor, recarga la página."
          action={{ label: 'Recargar', onClick: () => window.location.reload() }}
        />
      );
    }
    return this.props.children;
  }
}