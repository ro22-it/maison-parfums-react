import { useEffect, useMemo, useState } from 'react'
import { getCatalog, getCatalogOptions, type CatalogOptions } from './api/perfumeApi'
import type { FilterSelection } from './legacyFilters'
import type { Perfume } from './types/perfume'

const genders: Record<string, string> = { Мужской: 'MALE', Женский: 'FEMALE', Унисекс: 'UNISEX' }

export function useCatalog(query: string, gender: string, filters: FilterSelection, sort: string, similar: string | null, page: number) {
  const [items, setItems] = useState<Perfume[]>([])
  const [total, setTotal] = useState(0)
  const request = useMemo(() => ({ query, gender, filters, sort, similar, page }), [query, gender, filters, sort, similar, page])
  const [finished, setFinished] = useState<typeof request>()
  const loading = finished !== request
  const [error, setError] = useState('')
  const [options, setOptions] = useState<CatalogOptions>({ families: [], brands: [], notes: [] })
  const [optionsError, setOptionsError] = useState(false)

  useEffect(() => {
    const controller = new AbortController()
    getCatalogOptions(controller.signal).then(setOptions).catch(() => {
      if (!controller.signal.aborted) setOptionsError(true)
    })
    return () => controller.abort()
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    const { signal } = controller
    const { query, gender, filters, sort, similar, page } = request
    const params = new URLSearchParams({ page: String(page), size: '12', sort })
    if (query.trim()) params.set('query', query.trim())
    if (genders[gender]) params.set('gender', genders[gender])
    if (similar) params.set('similar', similar)
    for (const [field, values] of Object.entries(filters)) {
      for (const value of values ?? []) params.append(field, value)
    }
    const timer = window.setTimeout(async () => {
      try {
        const result = await getCatalog(params, signal)
        if (!signal.aborted) {
          setItems((previous) => page === 0 ? result.items : [...previous, ...result.items])
          setTotal(result.total)
          setError('')
        }
      } catch {
        if (!signal.aborted) setError('Не удалось загрузить каталог. Проверьте подключение к серверу.')
      } finally {
        if (!signal.aborted) setFinished(request)
      }
    }, query && page === 0 ? 180 : 0)
    return () => { controller.abort(); window.clearTimeout(timer) }
  }, [request])

  return { items, setItems, total, loading, error: loading ? '' : error, options, optionsError }
}

export function useSelection(field: 'similar' | 'notes', value: string | null, size: number) {
  const [result, setResult] = useState<{ key: string; items: Perfume[]; total: number }>()
  useEffect(() => {
    if (!value) return
    const controller = new AbortController()
    getCatalog(new URLSearchParams({ [field]: value, size: String(size) }), controller.signal)
      .then((data) => { if (!controller.signal.aborted) setResult({ key: value, ...data }) })
      .catch(() => undefined)
    return () => controller.abort()
  }, [field, value, size])
  return result?.key === value ? result : undefined
}
