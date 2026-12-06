import { useCallback, useEffect, useRef, useState } from 'react'
import { ApiError } from '../api/http'

export interface AsyncState<T> {
  data: T | null
  error: ApiError | null
  loading: boolean
  reload: () => void
  setData: (value: T) => void
}

function toApiError(e: unknown): ApiError {
  return e instanceof ApiError ? e : new ApiError(0, 'Something went wrong.')
}

/**
 * Loads data from the API and tracks loading / error / success.
 * Re-runs whenever `deps` change; ignores responses that arrive after a newer request started.
 */
export function useAsync<T>(load: () => Promise<T>, deps: readonly unknown[]): AsyncState<T> {
  const [data, setData] = useState<T | null>(null)
  const [error, setError] = useState<ApiError | null>(null)
  const [loading, setLoading] = useState(true)
  const [tick, setTick] = useState(0)
  const requestId = useRef(0)

  useEffect(() => {
    const id = ++requestId.current
    setLoading(true)
    setError(null)
    load()
      .then((result) => {
        if (id === requestId.current) setData(result)
      })
      .catch((e: unknown) => {
        if (id === requestId.current) setError(toApiError(e))
      })
      .finally(() => {
        if (id === requestId.current) setLoading(false)
      })
  }, [...deps, tick])

  const reload = useCallback(() => setTick((t) => t + 1), [])
  return { data, error, loading, reload, setData }
}

/** Runs a mutation (create/update/delete) and tracks its pending state and error. */
export function useMutation<A extends unknown[], R>(fn: (...args: A) => Promise<R>) {
  const [pending, setPending] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)

  const run = useCallback(
    async (...args: A): Promise<R | undefined> => {
      setPending(true)
      setError(null)
      try {
        return await fn(...args)
      } catch (e: unknown) {
        setError(toApiError(e))
        return undefined
      } finally {
        setPending(false)
      }
    },
    [fn],
  )

  return { run, pending, error, clearError: () => setError(null) }
}
