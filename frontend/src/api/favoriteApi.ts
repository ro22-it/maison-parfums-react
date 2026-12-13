import { apiRequest } from './httpClient'

export interface FavoritePerfume { id: number }

export function getFavorites() { return apiRequest<FavoritePerfume[]>('/api/v1/favorites') }
export function addFavorite(id: string | number) { return apiRequest<void>(`/api/v1/favorites/${id}`, { method: 'PUT' }) }
export function removeFavorite(id: string | number) { return apiRequest<void>(`/api/v1/favorites/${id}`, { method: 'DELETE' }) }
