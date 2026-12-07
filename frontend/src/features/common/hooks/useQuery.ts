import { useState, useEffect, useCallback, useRef } from 'react';

interface CacheEntry<T> {
  data: T;
  timestamp: number;
  stale: boolean;
}

interface UseQueryOptions<T> {
  staleTime?: number;
  refetchInterval?: number;
  enabled?: boolean;
  placeholderData?: T;
}

interface UseQueryResult<T> {
  data: T | null;
  loading: boolean;
  error: Error | null;
  refetch: () => Promise<void>;
  invalidate: () => void;
  mutate: (newData: T) => void;
}

// Cache global compartido entre todas las instancias
export const queryCache = new Map<string, CacheEntry<unknown>>();
const subscribers = new Map<string, Set<() => void>>();

export function clearQueryCache() {
  queryCache.clear();
  subscribers.clear();
}

function notify(key: string) {
  subscribers.get(key)?.forEach((cb) => cb());
}

function getCacheKey(key: string | string[]): string {
  return Array.isArray(key) ? JSON.stringify(key) : key;
}

export function useQuery<T>(
  key: string | string[],
  fetcher: () => Promise<T>,
  options: UseQueryOptions<T> = {}
): UseQueryResult<T> {
  const {
    staleTime = 5 * 60 * 1000,
    refetchInterval,
    enabled = true,
    placeholderData,
  } = options;

  const cacheKey = getCacheKey(key);
  const fetcherRef = useRef(fetcher);
  fetcherRef.current = fetcher;

  // Initialize state from cache or placeholder
  const getInitialData = () => {
    const entry = queryCache.get(cacheKey);
    if (entry && Date.now() - entry.timestamp < staleTime) {
      return entry.data as T;
    }
    return placeholderData ?? null;
  };

  const [data, setData] = useState<T | null>(getInitialData);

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

  // Initial fetch
  useEffect(() => {
    if (enabled) {
      const entry = queryCache.get(cacheKey);
      if (entry && Date.now() - entry.timestamp < staleTime) {
        setData(entry.data as T);
        setLoading(false);
      } else {
        execute();
      }
    }
  }, [execute, enabled, cacheKey, staleTime]);

  // Polling
  useEffect(() => {
    if (!refetchInterval || !enabled) return;

    const id = setInterval(() => execute(true), refetchInterval);
    return () => clearInterval(id);
  }, [execute, refetchInterval, enabled]);

  // Subscribe to invalidation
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
    (newData: T) => {
      queryCache.set(cacheKey, { data: newData, timestamp: Date.now(), stale: false });
      setData(newData);
      notify(cacheKey);
    },
    [cacheKey]
  );

  const refetch = useCallback(() => execute(false), [execute]);

  return { data, loading, error, refetch, invalidate, mutate };
}

export function invalidateQueries(keyPrefix: string | string[]) {
  const prefix = getCacheKey(keyPrefix);
  for (const [key, entry] of queryCache.entries()) {
    if (key.startsWith(prefix)) {
      entry.stale = true;
      notify(key);
    }
  }
}