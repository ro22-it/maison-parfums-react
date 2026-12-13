import { bestBottleIds, isBottle } from './offerDisplay'
import type { Perfume, PriceOffer } from './types/perfume'
import type { Review } from './api/reviewApi'
import PerfumeImage from './PerfumeImage'
import { ProfileSections } from './ProfileSections'

function offerCaption(offer: PriceOffer) {
  if (offer.status === 'UNAVAILABLE') return 'Нет в наличии в магазине'
  if (offer.demo || offer.source === 'DEMO') return 'Учебная цена · ссылка на товар не подключена'
  const date = offer.checkedAt ? new Date(offer.checkedAt).toLocaleDateString('ru-RU') : ''
  if (offer.priceCondition?.includes('снимок страницы')) return `${offer.priceCondition}${date ? ` · около ${date}` : ''}`
  const condition = offer.priceCondition ? `${offer.priceCondition} · ` : ''
  if (offer.source === 'FEED') return `${condition}Обновлено из фида${date ? ` · ${date}` : ''}`
  return `${condition}Проверено вручную${date ? ` · ${date}` : ''}`
}

interface Props {
  perfume: Perfume
  offers: PriceOffer[]
  related: Perfume[]
  reviews: Review[]
  reviewRating: number
  reviewText: string
  reviewError: string
  reviewSubmitting: boolean
  isFavorite: boolean
  isCompared: boolean
  onNote: (name: string) => void
  onFavorite: () => void
  onCompare: () => void
  onReviewRating: (rating: number) => void
  onReviewText: (text: string) => void
  onSubmitReview: () => void
  onOrder: () => void
}

export default function PerfumePage({ perfume, offers, related, reviews, reviewRating, reviewText, reviewError, reviewSubmitting, isFavorite, isCompared, onNote, onFavorite, onCompare, onReviewRating, onReviewText, onSubmitReview, onOrder }: Props) {
  const gender = perfume.gender === 'MALE' || perfume.gender === 'Мужской' ? 'Мужской' : perfume.gender === 'FEMALE' || perfume.gender === 'Женский' ? 'Женский' : 'Унисекс'
  const best = bestBottleIds(offers)
  const sortedOffers = [...offers].sort((a, b) => Number(isBottle(b)) - Number(isBottle(a)) ||
    a.volumeMl - b.volumeMl || a.price - b.price)
  const volumes = [...new Set([...(perfume.vols ?? []), ...offers.filter((offer) => isBottle(offer) && offer.status !== 'UNAVAILABLE' && !offer.demo).map((offer) => offer.volumeMl)])].sort((a, b) => a - b)

  return <>
    <section className="p-hero perfume-product-hero">
      <div className="p-hero__media">
        <span className="big-initial" aria-hidden="true">{perfume.name[0]}</span>
        <PerfumeImage src={perfume.imageUrl} alt={`${perfume.name} — ${perfume.brand}`} />
        {perfume.imageUrl?.includes('fimgs.net') && <span className="photo-credit">Фото: Fragrantica</span>}
      </div>
      <div className="p-hero__info">
        <nav className="crumbs" aria-label="Навигация"><a href="#catalog">Каталог</a><span>/</span><span>{perfume.brand}</span></nav>
        <h1 className="p-title">{perfume.name}</h1>
        <div className="p-brand">{perfume.brand}</div>
        {perfume.popularityRank && <a className="ranking-source" href={perfume.sourceUrl} target="_blank" rel="noreferrer">
          №{perfume.popularityRank} в топе · {perfume.votes?.toLocaleString('ru-RU')} оценок на Fragrantica ↗
        </a>}
        <div className="p-meta"><div><small>Год</small><b>{perfume.year ?? '—'}</b></div><div><small>Концентрация</small><b>{perfume.conc || '—'}</b></div><div><small>Для кого</small><b>{gender}</b></div></div>
        <p className="p-short">{perfume.shortDescription || perfume.description || 'Описание аромата будет дополнено в каталоге.'}</p>
        {volumes.length > 0 && <div className="p-vols"><div className="filter__label">Объёмы</div><div className="chips">{volumes.map((volume) => <span className="chip" key={volume}>{volume} мл</span>)}</div></div>}
        {perfume.shopPrice != null && <p className="perfume-product-price">Цена Maison Parfums: <strong>{perfume.shopPrice.toLocaleString('ru-RU')} ₽</strong>{perfume.shopPriceDemo ? ' · учебная цена' : ''}</p>}
        <div className="p-actions perfume-product-actions">
          <button className="btn" type="button" onClick={onCompare}>{isCompared ? 'В сравнении ✓' : 'Добавить к сравнению'}</button>
          <button className="btn btn--ghost" type="button" onClick={() => document.getElementById('product-similar')?.scrollIntoView({ behavior: 'smooth' })}>Похожие ароматы</button>
          <button className="btn btn--ghost" type="button" onClick={onFavorite}>{isFavorite ? '♥ В избранном' : '♡ В избранное'}</button>
          {perfume.available && perfume.shopPrice != null && <button className="btn btn--ghost" type="button" onClick={onOrder}>{perfume.shopPriceDemo ? 'Учебный заказ' : 'Заказать'}</button>}
        </div>
      </div>
    </section>

    <ProfileSections perfume={perfume} onNote={onNote} />

    <section className="p-section" id="product-reviews"><div className="p-section__grid">
      <h2 className="p-section__title"><small>06</small>Отзывы и оценки</h2>
      <div className="perfume-product-extra">
        {reviews.length ? <><div className="rating-sum"><b>{(reviews.reduce((sum, review) => sum + review.rating, 0) / reviews.length).toFixed(1)}</b><span>{'★'.repeat(Math.round(reviews.reduce((sum, review) => sum + review.rating, 0) / reviews.length))}<small>{reviews.length} оценок</small></span></div><div className="reviews">{reviews.map((review) => <article className="review" key={review.id}><div className="review__who"><b>{review.authorName}</b><small>{new Date(review.createdAt).toLocaleDateString('ru-RU')}</small></div><div><span className="stars" aria-label={`${review.rating} из 5`}>{'★'.repeat(review.rating)}{'☆'.repeat(5 - review.rating)}</span><p className="review__text">{review.reviewText}</p></div></article>)}</div></> : <p className="reviews-empty">Пока нет ни одной оценки — будьте первым.</p>}
        <form className="review-form product-review-form" noValidate onSubmit={(event) => { event.preventDefault(); onSubmitReview() }}>
          <div className="product-review-form__rating"><span>Ваша оценка</span><div role="group" aria-label="Ваша оценка">{[1, 2, 3, 4, 5].map((rating) => <button type="button" className={rating <= reviewRating ? 'is-selected' : ''} aria-label={`${rating} из 5`} aria-pressed={rating === reviewRating} key={rating} onClick={() => onReviewRating(rating)}>★</button>)}</div></div>
          <label className="product-review-form__label" htmlFor="product-review-text">Ваш отзыв</label>
          <textarea id="product-review-text" value={reviewText} onChange={(event) => onReviewText(event.target.value)} minLength={5} maxLength={1000} placeholder="Как вам аромат? На что похож, сколько держится?" />
          {reviewError && <p className="form-err" role="alert">{reviewError}</p>}
          <button className="btn" type="submit" disabled={reviewSubmitting}>{reviewSubmitting ? 'Публикуем…' : 'Опубликовать отзыв'}</button>
        </form>
      </div>
    </div></section>

    <section className="p-section" id="product-offers">
      <div className="p-section__grid">
        <h2 className="p-section__title"><small>07</small>Где купить</h2>
        <div className="perfume-product-extra">{sortedOffers.length ? <>
          <div className="offers-list">{sortedOffers.map(offer => {
            const key = offer.id ?? `${offer.storeName}-${offer.volumeMl}-${offer.packaging}`
            const unavailable = offer.status === 'UNAVAILABLE'
            const label = offer.packaging === 'TESTER' ? ' · тестер' : offer.packaging === 'SAMPLE' ? ' · пробник' : ''
            const content = <>
              <span>{offer.storeName} · {offer.volumeMl} мл{label}
                {offer.id && best.has(offer.id) && <small className="best-price">Лучшая цена за {offer.volumeMl} мл</small>}
                <small>{offerCaption(offer)}</small>
              </span>
              <strong>{unavailable ? '—' : `${offer.price.toLocaleString('ru-RU')} ${offer.currency === 'RUB' ? '₽' : offer.currency}`}</strong>
            </>
            return unavailable || offer.demo || offer.source === 'DEMO'
              ? <div className="offer-row" key={key}>{content}</div>
              : <a className="offer-row" key={key} href={offer.productUrl} target="_blank" rel="noreferrer">{content}</a>
          })}</div>
          <p className="muted perfume-page__price-note">Перед покупкой проверьте актуальную цену и наличие в магазине.</p>
        </> : <p className="muted">Для этого аромата пока нет предложений магазинов.</p>}</div>
      </div>
    </section>
    {!!related.length && <section className="p-section" id="product-similar"><div className="perfume-product-similar"><div className="kicker">Если понравился этот</div><h2 className="h2">Похожие <em>ароматы</em></h2><div className="rail">{related.map((item) => <a className="product-related-card" href={`#/perfume/${item.id}`} key={item.id}><span className="product-related-card__media"><PerfumeImage src={item.imageUrl} alt={`${item.name} — ${item.brand}`} lazy /></span><span className="product-related-card__brand">{item.brand}</span><strong>{item.name}</strong><span className="product-related-card__more">Подробнее ↗</span></a>)}</div></div></section>}
  </>
}
