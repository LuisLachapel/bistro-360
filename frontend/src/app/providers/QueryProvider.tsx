import { createContext, useContext, type ReactNode } from 'react';
import { invalidateQueries } from '@/features/common/hooks/useQuery';

interface QueryProviderValue {
  invalidateQueries: typeof invalidateQueries;
}

const QueryContext = createContext<QueryProviderValue | null>(null);

export function QueryProvider({ children }: { children: ReactNode }) {
  return (
    <QueryContext.Provider value={{ invalidateQueries }}>
      {children}
    </QueryContext.Provider>
  );
}

export function useQueryClient() {
  const ctx = useContext(QueryContext);
  if (!ctx) throw new Error('useQueryClient must be used within QueryProvider');
  return ctx;
}