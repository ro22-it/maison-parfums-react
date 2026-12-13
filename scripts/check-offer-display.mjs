import assert from 'node:assert/strict'
import { bestAvailableOffer } from '../frontend/src/offerDisplay.ts'

const demo = { price: 500, source: 'DEMO' }
const store = { price: 750, source: 'MANUAL' }
const card = { ...store, priceCondition: 'По карте' }
const missing = { ...store, status: 'UNAVAILABLE', price: 100 }
const offers = [missing, demo, card, store]
assert.equal(bestAvailableOffer(offers), store)
assert.equal(bestAvailableOffer([demo, missing]), demo)
assert.equal(bestAvailableOffer([missing]), undefined)
assert.equal(bestAvailableOffer([]), undefined)
assert.equal(bestAvailableOffer([store, { ...card, price: 700 }]).price, 700)
assert.deepEqual(offers, [missing, demo, card, store])
console.log('Проверки выбора предложения пройдены')
