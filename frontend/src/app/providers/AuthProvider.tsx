import { type ReactNode } from 'react';
import { AuthProvider as AuthContextProvider } from '@/features/auth/context';

export function AuthProvider({ children }: { children: ReactNode }) {
  return <AuthContextProvider>{children}</AuthContextProvider>;
}