import type { Perfume } from '../types/perfume'
import { apiRequest } from './httpClient'

interface BackendPerfume {
  id: number
  externalKey: string
  name: string
  brand: string
  year: number | null
  gender: string
  family: string
  imageUrl?: string
  shopPrice?: number | null
  shopPriceDemo?: boolean
  description?: string
  availableQuantity: number
  isStopListed: boolean
  offers?: Perfume['offers']
  notes?: string[]
}

interface LegacyProfile {
  conc: string
  short: string
  desc: string
  notes: { top: string[]; mid: string[]; base: string[] }
  accords: { name: string; value: number }[]
  seasons: string[]
  times: string[]
  occ: string[]
  occSource?: 'community'
  lon: number
  sil: number
  vols: number[]
  tip: string
  popularityRank?: number
  votes?: number
  sourceUrl?: string
  flatNotes?: boolean
  catalogOrder?: number
}

function adaptPerfume(perfume: BackendPerfume, profile?: LegacyProfile): Perfume {
  const gender = perfume.gender === 'MALE' ? 'Мужской' : perfume.gender === 'FEMALE' ? 'Женский' : 'Унисекс'
  return {
    id: perfume.id,
    externalKey: perfume.externalKey,
    name: perfume.name,
    brand: perfume.brand,
    year: perfume.year,
    gender,
    family: perfume.family,
    description: profile?.desc ?? perfume.description ?? '',
    notes: profile ? [...profile.notes.top, ...profile.notes.mid, ...profile.notes.base] : perfume.notes ?? [],
    notePyramid: profile?.notes,
    conc: profile?.conc,
    accords: profile?.accords,
    seasons: profile?.seasons,
    times: profile?.times,
    occ: profile?.occ,
    occSource: profile?.occSource,
    lon: profile?.lon,
    sil: profile?.sil,
    vols: profile?.vols,
    tip: profile?.tip,
    shortDescription: profile?.short ?? perfume.description ?? '',
    popularityRank: profile?.popularityRank,
    votes: profile?.votes,
    sourceUrl: profile?.sourceUrl,
    flatNotes: profile?.flatNotes,
    catalogOrder: profile?.catalogOrder,
    imageUrl: perfume.imageUrl,
    offers: perfume.offers,
    shopPrice: perfume.shopPrice,
    shopPriceDemo: perfume.shopPriceDemo,
    stock: perfume.availableQuantity,
    available: !perfume.isStopListed && perfume.availableQuantity > 0,
  }
}

export function updateShopPrice(perfumeId: number, price: number) {
  return apiRequest<{ perfumeId: number; shopPrice: number; shopPriceDemo: boolean }>(
    `/api/v1/perfumes/${perfumeId}/shop-price`, { method: 'PUT', body: JSON.stringify({ price }) })
}

interface CatalogResponse {
  items: { perfume: BackendPerfume; profile?: LegacyProfile }[]
  totalElements: number
}

export interface CatalogOptions {
  notes: string[]
  brands: string[]
  families: string[]
}

export function getCatalogOptions(signal: AbortSignal) {
  return apiRequest<CatalogOptions>('/api/v1/perfumes/options', { signal })
}

export async function getCatalog(params: URLSearchParams, signal?: AbortSignal) {
  const page = await apiRequest<CatalogResponse>(`/api/v1/perfumes/catalog?${params}`, { signal })
  return { items: page.items.map(({ perfume, profile }) => adaptPerfume(perfume, profile)), total: page.totalElements }
}

export async function getByIds(ids: string[], signal: AbortSignal) {
  const items: Perfume[] = []
  const valid = ids.filter((id) => /^\d+$/.test(id))
  for (let offset = 0; offset < valid.length; offset += 100) {
    const params = new URLSearchParams({ ids: valid.slice(offset, offset + 100).join(','), size: '100' })
    items.push(...(await getCatalog(params, signal)).items)
  }
  return items
}

export async function getPerfume(id: string | number): Promise<Perfume> {
  const [detail, page] = await Promise.all([
    apiRequest<BackendPerfume>(`/api/v1/perfumes/${id}`),
    apiRequest<CatalogResponse>(`/api/v1/perfumes/catalog?ids=${encodeURIComponent(id)}`),
  ])
  return adaptPerfume(detail, page.items[0]?.profile)
}
