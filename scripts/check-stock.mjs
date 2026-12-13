import assert from 'node:assert/strict'
import { batchStatus, restockPlan } from '../frontend/src/stockCalculations.ts'

for (const [daysUntilExpiration, quantityAvailable, expected] of [
  [-1, 3, 'expired'], [-1, 0, 'empty'], [0, 1, 'soon'], [30, 2, 'soon'], [31, 1, 'fresh'],
]) {
  assert.equal(batchStatus({ daysUntilExpiration, quantityAvailable }), expected)
}

const inventory = [3, 5, 6, 0].map(totalAvailable => ({ totalAvailable }))
assert.deepEqual(restockPlan(inventory, 5).map(row => row.needed), [5, 2])
assert.deepEqual(restockPlan(inventory, 1).map(row => row.needed), [1])
for (const invalid of [0, -1, 1.5, NaN]) assert.deepEqual(restockPlan(inventory, invalid), [])
console.log('Границы сроков и расчёт пополнения проверены')
