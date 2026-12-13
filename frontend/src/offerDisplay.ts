import type { PriceOffer } from './types/perfume'

export function bestAvailableOffer(offers: PriceOffer[]) {
  // Учебная цена не должна скрывать ссылку на настоящее предложение.
  const demo = (offer: PriceOffer) => Number(offer.demo || offer.source === 'DEMO')
  return offers.filter((offer) => offer.status !== 'UNAVAILABLE')
    .sort((a, b) => demo(a) - demo(b) || a.price - b.price ||
      Number(Boolean(a.priceCondition)) - Number(Boolean(b.priceCondition)))[0]
}
