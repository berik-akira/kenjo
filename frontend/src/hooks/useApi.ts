import { useCallback, useEffect, useRef, useState } from 'react'
import { ApiError } from '@/api/client'

interface UseApiOptions {
  /** Интервал опроса, мс. Нужен карте зала — статусы меняет агент и биллинг. */
  pollMs?: number
  /** Не выполнять запрос (например, пока не выбран клиент). */
  skip?: boolean
}

interface UseApiResult<T> {
  data: T | null
  error: ApiError | null
  loading: boolean
  reload: () => void
}

/**
 * Минимальная замена кэш-библиотеке: запрос, состояние, опрос по таймеру.
 *
 * <p>Опрос намеренно не поднимает флаг loading — иначе карта зала мигала бы
 * скелетоном каждые несколько секунд.
 */
export function useApi<T>(
  fetcher: () => Promise<T>,
  deps: readonly unknown[],
  options: UseApiOptions = {},
): UseApiResult<T> {
  const { pollMs, skip = false } = options

  const [data, setData] = useState<T | null>(null)
  const [error, setError] = useState<ApiError | null>(null)
  const [loading, setLoading] = useState(!skip)

  // Фетчер пересоздаётся на каждый рендер; держим свежий в ref,
  // чтобы таймер опроса не перезапускался и не тянул устаревшее замыкание.
  const fetcherRef = useRef(fetcher)
  fetcherRef.current = fetcher

  const aliveRef = useRef(true)
  useEffect(() => {
    aliveRef.current = true
    return () => {
      aliveRef.current = false
    }
  }, [])

  const run = useCallback(async (showSpinner: boolean) => {
    if (showSpinner) setLoading(true)
    try {
      const result = await fetcherRef.current()
      if (!aliveRef.current) return
      setData(result)
      setError(null)
    } catch (e) {
      if (!aliveRef.current) return
      setError(e instanceof ApiError ? e : new ApiError(0, 'network', 'Сервер недоступен'))
    } finally {
      if (aliveRef.current && showSpinner) setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (skip) {
      setLoading(false)
      return
    }
    void run(true)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, skip])

  useEffect(() => {
    if (skip || !pollMs) return
    const timer = window.setInterval(() => void run(false), pollMs)
    return () => window.clearInterval(timer)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, skip, pollMs])

  const reload = useCallback(() => void run(true), [run])

  return { data, error, loading, reload }
}

/** Перерисовка раз в секунду — для «живых» таймеров идущих сессий. */
export function useTicker(intervalMs = 1000): number {
  const [tick, setTick] = useState(() => Date.now())
  useEffect(() => {
    const timer = window.setInterval(() => setTick(Date.now()), intervalMs)
    return () => window.clearInterval(timer)
  }, [intervalMs])
  return tick
}
