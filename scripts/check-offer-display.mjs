import assert from 'node:assert/strict'
import { bestAvailableOffer, bestBottleIds } from '../frontend/src/offerDisplay.ts'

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

const bottles = [
  { ...store, id: 1, storeName: 'Aroma-Butik', volumeMl: 100, currency: 'RUB', price: 2637 },
  { ...store, id: 2, storeName: 'Randewoo', volumeMl: 100, currency: 'RUB', price: 3520 },
  { ...store, id: 3, storeName: 'Randewoo', volumeMl: 50, currency: 'RUB', price: 2100 },
]
const variants = [...bottles, { ...bottles[1], id: 4, packaging: 'TESTER', price: 950 },
  { ...bottles[0], id: 5, packaging: 'SAMPLE', price: 80 }]
assert.deepEqual([...bestBottleIds(variants)], [1])
assert.equal(bestAvailableOffer(variants).id, 3)
assert.equal(bestBottleIds([bottles[0], { ...bottles[1], status: 'UNAVAILABLE' }]).size, 0)
