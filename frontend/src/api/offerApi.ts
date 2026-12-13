import type { PriceOffer } from '../types/perfume'
import { apiRequest } from './httpClient'

export async function getOffers(perfumeId: string | number): Promise<PriceOffer[]> {
  return apiRequest<PriceOffer[]>(`/api/v1/perfumes/${perfumeId}/offers`)
}

export function getCatalogOffers(ids: string[], signal: AbortSignal) {
  return apiRequest<Record<string, PriceOffer[]>>(
    `/api/v1/perfumes/offers?ids=${ids.join(',')}`, { signal })
}

export function createOffer(input: { perfumeId: number; storeId: number; volumeMl: number; price: number; currency: 'RUB'; productUrl: string; priceCondition?: string }) {
  return apiRequest<PriceOffer>('/api/v1/offers', { method: 'POST', body: JSON.stringify(input) })
}

export interface PriceSyncResult {
  configuredStores: number
  stores: { storeId: number; scanned: number; updated: number; error: string | null }[]
}

export function syncPrices() {
  return apiRequest<PriceSyncResult>('/api/v1/offers/sync', { method: 'POST' })
}

export interface PriceSyncRun {
  id: number
  triggerType: 'MANUAL' | 'SCHEDULED'
  startedAt: string
  finishedAt: string
  configuredStores: number
  updatedOffers: number
  failedStores: number
}

export function getPriceSyncRuns() {
  return apiRequest<PriceSyncRun[]>('/api/v1/offers/sync-runs')
}
