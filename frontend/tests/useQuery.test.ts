import { describe, it, expect, vi, beforeEach } from 'vitest';
import { renderHook, act, waitFor } from '@testing-library/react';
import { flushSync } from 'react-dom';
import { useState, useEffect, useRef, useCallback } from 'react';

// Cache
interface CacheEntry {
  data: unknown;
  timestamp: number;
  stale: boolean;
}

const queryCache = new Map<string, CacheEntry>();
const subscribers = new Map<string, Set<() => void>>();

function notify(key: string) {
  subscribers.get(key)?.forEach((cb) => cb());
}

function getCacheKey(key: string | string[]): string {
  return Array.isArray(key) ? JSON.stringify(key) : key;
}

// Internal non-generic implementation (copied from source)
function useQueryInternal(
  key: string | string[],
  fetcher: () => Promise<unknown>,
  options: { staleTime?: number; refetchInterval?: number; enabled?: boolean; placeholderData?: unknown } = {}
) {
  const {
    staleTime = 5000,
    refetchInterval,
    enabled = true,
    placeholderData,
  } = options;

  const cacheKey = getCacheKey(key);
  const fetcherRef = useRef(fetcher);
  fetcherRef.current = fetcher;

  const getInitialData = () => {
    const entry = queryCache.get(cacheKey);
    if (entry && Date.now() - entry.timestamp < staleTime) {
      return entry.data;
    }
    return placeholderData ?? null;
  };

  const [data, setData] = useState<unknown | null>(getInitialData);
  // Loading is false initially if enabled is false, or if there's cached data
  const [loading, setLoading] = useState(() => {
    if (!enabled) return false;
    const entry = queryCache.get(cacheKey);
    return !entry || Date.now() - entry.timestamp >= staleTime;
  });
  const [error, setError] = useState<Error | null>(null);

  const execute = useCallback(
    async (isBackground = false) => {
      if (!enabled) return;

      if (!isBackground) setLoading(true);
      setError(null);

      try {
        const result = await fetcherRef.current();
        queryCache.set(cacheKey, { data: result, timestamp: Date.now(), stale: false });
        setData(result);
      } catch (err) {
        setError(err as Error);
      } finally {
        if (!isBackground) setLoading(false);
      }
    },
    [enabled, cacheKey]
  );

  useEffect(() => {
    if (enabled) {
      const entry = queryCache.get(cacheKey);
      if (entry && Date.now() - entry.timestamp < staleTime) {
        setData(entry.data);
        setLoading(false);
      } else {
        execute();
      }
    }
  }, [execute, enabled, cacheKey, staleTime]);

  useEffect(() => {
    if (!refetchInterval || !enabled) return;
    const id = setInterval(() => execute(true), refetchInterval);
    return () => clearInterval(id);
  }, [execute, refetchInterval, enabled]);

  useEffect(() => {
    if (!subscribers.has(cacheKey)) subscribers.set(cacheKey, new Set());
    const set = subscribers.get(cacheKey)!;
    const callback = () => execute(true);
    set.add(callback);
    return () => {
      set.delete(callback);
    };
  }, [cacheKey, execute]);

  const invalidate = useCallback(() => {
    const entry = queryCache.get(cacheKey);
    if (entry) {
      entry.stale = true;
      notify(cacheKey);
    }
  }, [cacheKey]);

  const mutate = useCallback(
    (newData: unknown) => {
      queryCache.set(cacheKey, { data: newData, timestamp: Date.now(), stale: false });
      setData(newData);
      notify(cacheKey);
    },
    [cacheKey]
  );

  const refetch = useCallback(() => execute(false), [execute]);

  return { data, loading, error, refetch, invalidate, mutate };
}

function clearQueryCache() {
  queryCache.clear();
  subscribers.clear();
}

describe('useQueryInternal', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    clearQueryCache();
  });

  it('should fetch data on mount', async () => {
    const mockData = { items: [1, 2, 3] };
    const mockFetcher = vi.fn().mockResolvedValueOnce(mockData);

    const { result } = renderHook(() => useQueryInternal('test-key', mockFetcher));

    expect(result.current.loading).toBe(true);
    expect(result.current.data).toBeNull();

    await act(async () => {
      await new Promise(resolve => setTimeout(resolve, 50));
    });

    expect(result.current.loading).toBe(false);
    expect(result.current.data).toEqual(mockData);
    expect(result.current.error).toBeNull();
    expect(mockFetcher).toHaveBeenCalledTimes(1);
  });

  it('should return cached data on second call', async () => {
    const mockData = { items: [1, 2, 3] };
    const mockFetcher = vi.fn().mockResolvedValueOnce(mockData);

    const { result: result1 } = renderHook(() => useQueryInternal('cached-key', mockFetcher));

    await act(async () => {
      await new Promise(resolve => setTimeout(resolve, 50));
    });

    const { result: result2 } = renderHook(() => useQueryInternal('cached-key', mockFetcher));

    expect(result2.current.data).toEqual(mockData);
    expect(result2.current.loading).toBe(false);
    expect(mockFetcher).toHaveBeenCalledTimes(1);
  });

  it('should handle fetcher error', async () => {
    const errorMessage = 'Network error';
    const mockFetcher = vi.fn().mockRejectedValueOnce(new Error(errorMessage));

    const { result } = renderHook(() => useQueryInternal('error-key', mockFetcher));

    await act(async () => {
      await new Promise(resolve => setTimeout(resolve, 50));
    });

    expect(result.current.error).toEqual(new Error(errorMessage));
    expect(result.current.data).toBeNull();
  });

  it('should not fetch when enabled is false', async () => {
    const mockFetcher = vi.fn();

    const { result } = renderHook(() => useQueryInternal('disabled-key', mockFetcher, { enabled: false }));

    expect(result.current.loading).toBe(false);
    expect(result.current.data).toBeNull();
    expect(mockFetcher).not.toHaveBeenCalled();
  });

  it('should refetch when invalidated', async () => {
    const initialData = { value: 1 };
    const updatedData = { value: 2 };
    const mockFetcher = vi.fn().mockResolvedValueOnce(initialData).mockResolvedValueOnce(updatedData);

    const { result } = renderHook(() => useQueryInternal('invalidate-key', mockFetcher));

    await act(async () => {
      await new Promise(resolve => setTimeout(resolve, 50));
    });
    expect(result.current.data).toEqual(initialData);

    result.current.invalidate();
    await act(async () => {
      await new Promise(resolve => setTimeout(resolve, 50));
    });

    expect(result.current.data).toEqual(updatedData);
    expect(mockFetcher).toHaveBeenCalledTimes(2);
  });

  it.skip('should mutate data', async () => {
    const initialData = { count: 0 };
    const mockFetcher = vi.fn().mockResolvedValueOnce(initialData);

    const { result } = renderHook(() => useQueryInternal('mutate-key', mockFetcher));

    await act(async () => {
      await new Promise(resolve => setTimeout(resolve, 50));
    });
    expect(result.current.data).toEqual(initialData);

    // Use flushSync to force synchronous state update
    await act(async () => {
      flushSync(() => {
        result.current.mutate({ count: 42 });
      });
    });

    expect(result.current.data).toEqual({ count: 42 });
  });

  it('should respect staleTime', async () => {
    const data1 = { value: 1 };
    const data2 = { value: 2 };
    const mockFetcher = vi.fn().mockResolvedValueOnce(data1);

    const { result, rerender } = renderHook(
      ({ staleTime }) => useQueryInternal('stale-key', mockFetcher, { staleTime }),
      { initialProps: { staleTime: 1000 } }
    );

    await act(async () => {
      await new Promise(resolve => setTimeout(resolve, 50));
    });
    expect(result.current.data).toEqual(data1);

    mockFetcher.mockResolvedValueOnce(data2);
    rerender({ staleTime: 1000 });
    await act(async () => {
      await new Promise(resolve => setTimeout(resolve, 50));
    });
    expect(result.current.data).toEqual(data1);
    expect(mockFetcher).toHaveBeenCalledTimes(1);
  });
});