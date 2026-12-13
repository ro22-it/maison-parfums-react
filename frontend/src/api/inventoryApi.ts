import { apiRequest } from './httpClient'

export interface InventoryItem { perfumeId: number; perfumeName: string; brand: string; totalAvailable: number; isStopListed: boolean; nearestExpiration: string | null; batchCount: number }
export interface HotRecommendation { perfumeId: number; perfumeName: string; brand: string; priority: number; reason: string }
export interface InventoryBatch { batchId: number; perfumeId: number; perfumeName: string; brand: string; deliveryNumber: string; quantityAvailable: number; expiresAt: string; daysUntilExpiration: number }
export interface StopListItem { perfumeId: number; perfumeName: string; brand: string; totalAvailable: number }
export interface InventoryMovement { type: 'DELIVERY' | 'ORDER' | 'RESTOCK'; reference: string; perfumeId: number; perfumeName: string; brand: string; quantityChange: number; happenedAt: string }

export const getInventory = () => apiRequest<InventoryItem[]>('/api/v1/inventory')
export const getBatches = () => apiRequest<InventoryBatch[]>('/api/v1/inventory/batches')
export const getHotRecommendations = () => apiRequest<HotRecommendation[]>('/api/v1/recommendations/hot')
export const getStopList = () => apiRequest<StopListItem[]>('/api/v1/inventory/stop-list')
export const getMovements = () => apiRequest<InventoryMovement[]>('/api/v1/inventory/movements?limit=50')
export function createDelivery(input: { supplierId: number; deliveryNumber: string; deliveredAt: string; items: { perfumeId: number; quantity: number; unitCost: number; shelfLifeDays: number }[] }) {
  return apiRequest<{ id: number }>('/api/v1/deliveries', { method: 'POST', body: JSON.stringify(input) })
}
