import { describe, it, expect, vi, beforeEach } from 'vitest';
import { renderHook, act, waitFor } from '@testing-library/react';
import { type ReactNode } from 'react';
import { AuthProvider, useAuth } from '../context';
import { api } from '@/features/common/api/client';

function wrapper({ children }: { children: ReactNode }) {
  return <AuthProvider>{children}</AuthProvider>;
}

describe('AuthContext', () => {
  beforeEach(() => {
    api.clearTokens();
    vi.clearAllMocks();
  });

  it('login sets user and isAuthenticated', async () => {
    const { result } = renderHook(() => useAuth(), { wrapper });

    // Esperar a que hydrate (al montar) termine
    await waitFor(() => expect(result.current.state.isHydrating).toBe(false));

    await act(async () => {
      await result.current.login('admin@bistro360.local', 'password123');
    });

    expect(result.current.state.isAuthenticated).toBe(true);
    expect(result.current.state.user?.email).toBe('admin@bistro360.local');
    expect(result.current.state.user?.roles).toContain('ADMIN');
    // Token en memoria del cliente
    expect(api.getAccessToken()).toMatch(/^mock-access-token-/);
  });

  it('login with invalid credentials throws and keeps unauthenticated', async () => {
    const { result } = renderHook(() => useAuth(), { wrapper });

    await waitFor(() => expect(result.current.state.isHydrating).toBe(false));

    await act(async () => {
      await expect(
        result.current.login('admin@bistro360.local', 'wrong-password')
      ).rejects.toThrow();
    });

    expect(result.current.state.isAuthenticated).toBe(false);
    expect(result.current.state.user).toBeNull();
  });

  it('logout clears state', async () => {
    const { result } = renderHook(() => useAuth(), { wrapper });

    await waitFor(() => expect(result.current.state.isHydrating).toBe(false));

    await act(async () => {
      await result.current.login('waiter@bistro360.local', 'password123');
    });
    expect(result.current.state.isAuthenticated).toBe(true);

    await act(async () => {
      await result.current.logout();
    });

    expect(result.current.state.isAuthenticated).toBe(false);
    expect(result.current.state.user).toBeNull();
    expect(api.getAccessToken()).toBeNull();
  });

  it('hydrate restores session when access token valid', async () => {
    // Simular token válido en memoria (como si login previo lo hubiera guardado)
    api.setAccessToken('mock-access-token-1');

    const { result } = renderHook(() => useAuth(), { wrapper });

    await waitFor(() => expect(result.current.state.isHydrating).toBe(false));

    expect(result.current.state.isAuthenticated).toBe(true);
    expect(result.current.state.user?.email).toBe('admin@bistro360.local');
  });

  it('hydrate without token leaves user unauthenticated', async () => {
    const { result } = renderHook(() => useAuth(), { wrapper });

    await waitFor(() => expect(result.current.state.isHydrating).toBe(false));

    expect(result.current.state.isAuthenticated).toBe(false);
    expect(result.current.state.user).toBeNull();
  });

  it('hasRole returns true when user has any required role', async () => {
    const { result } = renderHook(() => useAuth(), { wrapper });

    await waitFor(() => expect(result.current.state.isHydrating).toBe(false));

    await act(async () => {
      await result.current.login('waiter@bistro360.local', 'password123');
    });

    expect(result.current.hasRole(['WAITER'])).toBe(true);
    expect(result.current.hasRole(['ADMIN', 'WAITER'])).toBe(true);
    expect(result.current.hasRole(['ADMIN'])).toBe(false);
  });
});