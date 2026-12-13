import type { InventoryBatch, InventoryItem } from './api/inventoryApi'

export function batchStatus(batch: InventoryBatch) {
  if (batch.quantityAvailable === 0) return 'empty'
  if (batch.daysUntilExpiration < 0) return 'expired'
  if (batch.daysUntilExpiration <= 30) return 'soon'
  return 'fresh'
}

export function restockPlan(inventory: InventoryItem[], target: number) {
  if (!Number.isSafeInteger(target) || target < 1) return []
  return inventory.filter(item => item.totalAvailable < target)
    .map(item => ({ ...item, needed: target - item.totalAvailable }))
    .sort((a, b) => b.needed - a.needed)
}
