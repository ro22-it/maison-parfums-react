import type { PriceOffer } from './types/perfume'

export function bestAvailableOffer(offers: PriceOffer[]) {
  // Учебная цена не должна скрывать ссылку на настоящее предложение.
  const demo = (offer: PriceOffer) => Number(offer.demo || offer.source === 'DEMO')
  return offers.filter((offer) => isBottle(offer) && offer.status !== 'UNAVAILABLE')
    .sort((a, b) => demo(a) - demo(b) || a.price - b.price ||
      Number(Boolean(a.priceCondition)) - Number(Boolean(b.priceCondition)))[0]
}

export function isBottle(offer: PriceOffer) {
  return !offer.packaging || offer.packaging === 'BOTTLE'
}

export function bestBottleIds(offers: PriceOffer[]) {
  const best = new Set<number>()
  const groups = new Map<string, PriceOffer[]>()
  for (const offer of offers) {
    if (!isBottle(offer) || offer.demo || offer.source === 'DEMO' || offer.status === 'UNAVAILABLE') continue
    const key = offer.volumeMl + offer.currency
    const group = groups.get(key) ?? []
    group.push(offer)
    groups.set(key, group)
  }
  for (const group of groups.values()) {
    if (new Set(group.map(offer => offer.storeName)).size < 2) continue
    const price = Math.min(...group.map(offer => offer.price))
    for (const offer of group) if (offer.id && offer.price === price) best.add(offer.id)
  }
  return best
}
