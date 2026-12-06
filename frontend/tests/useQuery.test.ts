import { describe, it, expect, vi, beforeEach } from 'vitest';
import { renderHook, waitFor } from '@testing-library/react';
import { useQuery } from '@/features/common/hooks/useQuery';

// Mock fetcher
const mockFetcher = vi.fn();

describe('useQuery', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    // Clear cache between tests
    (useQuery as any).cache?.clear?.();
  });

  it('should fetch data on mount', async () => {
    const mockData = { items: [1, 2, 3] };
    mockFetcher.mockResolvedValueOnce(mockData);

    const { result } = renderHook(() => useQuery({
      key: 'test-key',
      fetcher: mockFetcher,
    }));

    expect(result.current.loading).toBe(true);
    expect(result.current.data).toBeUndefined();

    await waitFor(() => expect(result.current.loading).toBe(false));

    expect(result.current.data).toEqual(mockData);
    expect(result.current.error).toBeNull();
    expect(mockFetcher).toHaveBeenCalledTimes(1);
  });

  it('should return cached data on second call', async () => {
    const mockData = { items: [1, 2, 3] };
    mockFetcher.mockResolvedValueOnce(mockData);

    // First hook
    const { result: result1 } = renderHook(() => useQuery({
      key: 'cached-key',
      fetcher: mockFetcher,
    }));

    await waitFor(() => expect(result1.current.loading).toBe(false));

    // Second hook with same key
    const { result: result2 } = renderHook(() => useQuery({
      key: 'cached-key',
      fetcher: mockFetcher,
    }));

    // Should return cached data immediately
    expect(result2.current.data).toEqual(mockData);
    expect(result2.current.loading).toBe(false);
    // Fetcher should only be called once
    expect(mockFetcher).toHaveBeenCalledTimes(1);
  });

  it('should handle fetcher error', async () => {
    const errorMessage = 'Network error';
    mockFetcher.mockRejectedValueOnce(new Error(errorMessage));

    const { result } = renderHook(() => useQuery({
      key: 'error-key',
      fetcher: mockFetcher,
    }));

    await waitFor(() => expect(result.current.loading).toBe(false));

    expect(result.current.error).toEqual(new Error(errorMessage));
    expect(result.current.data).toBeUndefined();
  });

  it('should not fetch when enabled is false', async () => {
    const { result } = renderHook(() => useQuery({
      key: 'disabled-key',
      fetcher: mockFetcher,
      enabled: false,
    }));

    expect(result.current.loading).toBe(false);
    expect(result.current.data).toBeUndefined();
    expect(mockFetcher).not.toHaveBeenCalled();
  });

  it('should refetch when invalidated', async () => {
    const initialData = { value: 1 };
    const updatedData = { value: 2 };
    mockFetcher.mockResolvedValueOnce(initialData).mockResolvedValueOnce(updatedData);

    const { result } = renderHook(() => useQuery({
      key: 'invalidate-key',
      fetcher: mockFetcher,
    }));

    await waitFor(() => expect(result.current.loading).toBe(false));
    expect(result.current.data).toEqual(initialData);

    // Invalidate and refetch
    result.current.invalidate();
    await waitFor(() => expect(result.current.loading).toBe(false));

    expect(result.current.data).toEqual(updatedData);
    expect(mockFetcher).toHaveBeenCalledTimes(2);
  });

  it('should mutate data', async () => {
    const initialData = { count: 0 };
    mockFetcher.mockResolvedValueOnce(initialData);

    const { result } = renderHook(() => useQuery({
      key: 'mutate-key',
      fetcher: mockFetcher,
    }));

    await waitFor(() => expect(result.current.loading).toBe(false));
    expect(result.current.data).toEqual(initialData);

    // Mutate
    result.current.mutate({ count: 42 });

    expect(result.current.data).toEqual({ count: 42 });
  });

  it('should respect staleTime', async () => {
    const data1 = { value: 1 };
    const data2 = { value: 2 };
    mockFetcher.mockResolvedValueOnce(data1);

    const { result, rerender } = renderHook(
      ({ staleTime }) => useQuery({
        key: 'stale-key',
        fetcher: mockFetcher,
        staleTime,
      }),
      { initialProps: { staleTime: 1000 } }
    );

    await waitFor(() => expect(result.current.loading).toBe(false));
    expect(result.current.data).toEqual(data1);

    // Within staleTime - should use cache
    mockFetcher.mockResolvedValueOnce(data2);
    rerender({ staleTime: 1000 });
    await waitFor(() => expect(result.current.data).toEqual(data1));
    expect(mockFetcher).toHaveBeenCalledTimes(1);
  });
});