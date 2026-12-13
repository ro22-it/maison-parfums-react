export type Gender = 'MALE' | 'FEMALE' | 'UNISEX' | 'Мужской' | 'Женский' | 'Унисекс'

export interface PriceOffer {
  packaging?: 'BOTTLE' | 'TESTER' | 'SAMPLE'
  id?: number
  storeName: string
  volumeMl: number
  price: number
  currency: string
  productUrl: string
  priceCondition?: string | null
  checkedAt?: string
  source?: 'DEMO' | 'MANUAL' | 'FEED'
  status?: 'ACTIVE' | 'UNAVAILABLE'
  demo?: boolean
}

export interface Perfume {
  id: string | number
  externalKey?: string
  name: string
  brand: string
  year: number | null
  gender: Gender
  family: string
  description: string
  notes: string[]
  imageUrl?: string
  shopPrice?: number | null
  shopPriceDemo?: boolean
  stock: number
  available: boolean
  offers?: PriceOffer[]
  conc?: string
  seasons?: string[]
  times?: string[]
  occ?: string[]
  occSource?: 'community'
  lon?: number
  sil?: number
  vols?: number[]
  accords?: { name: string; value: number }[]
  notePyramid?: { top: string[]; mid: string[]; base: string[] }
  tip?: string
  shortDescription?: string
  popularityRank?: number
  votes?: number
  sourceUrl?: string
  flatNotes?: boolean
  catalogOrder?: number
}
