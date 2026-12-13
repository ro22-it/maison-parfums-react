import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react'
import { getPerfume, getByIds } from './api/perfumeApi'
import { bestAvailableOffer } from './offerDisplay'
import { getOffers, getCatalogOffers } from './api/offerApi'
import { addFavorite, getFavorites, removeFavorite } from './api/favoriteApi'
import { createReview, getReviews, type Review } from './api/reviewApi'
import { apiRequest } from './api/httpClient'
import { isAuthenticated, login, logout, register, type AuthUser } from './api/authApi'
import InventoryPanel from './InventoryPanel'
import { createOrder, getOrders, orderStatusLabel, type Order } from './api/orderApi'
import type { Perfume } from './types/perfume'
import { FILTER_GROUPS, type FilterKey, type FilterSelection } from './legacyFilters'
import { CompareDetails } from './ProfileSections'
import { useCatalog, useSelection } from './useCatalog'
import { describeNote } from './data/noteInfo'
import PerfumeImage from './PerfumeImage'
import PerfumePage from './PerfumePage'
import TagFilterInput from './TagFilterInput'
import type { InventoryItem } from './api/inventoryApi'
import './legacy.css'
import './auth.css'

const aromaWord = (count: number) => count % 10 === 1 && count % 100 !== 11 ? 'аромат' : [2, 3, 4].includes(count % 10) && (count % 100 < 12 || count % 100 > 14) ? 'аромата' : 'ароматов'

function App() {
  const [query, setQuery] = useState('')
  const [gender, setGender] = useState('Все')
  const [filterRevision, setFilterRevision] = useState(0)
  const [selectedFilters, setSelectedFilters] = useState<FilterSelection>({})
  const [selectedNote, setSelectedNote] = useState<string | null>(null)
  const [sort, setSort] = useState('popular')
  const [similarId, setSimilarId] = useState<string | null>(null)
  const [page, setPage] = useState(0)
  const [routeId, setRouteId] = useState(() => window.location.hash.match(/^#\/perfume\/([^/]+)$/)?.[1] ?? null)
  const [introVisible, setIntroVisible] = useState(!routeId)
  const [videoPlaying, setVideoPlaying] = useState(false)
  const videoRef = useRef<HTMLVideoElement>(null)
  const [headerDark, setHeaderDark] = useState(() => window.scrollY < window.innerHeight - 80)
  const { items: visible, setItems: setPerfumes, total, loading, error: loadError, options, optionsError } =
    useCatalog(query, gender, selectedFilters, sort, similarId, page)
  const { families, brands, notes: noteOptions } = options
  const related = useSelection('similar', routeId, 8)?.items ?? []
  const examples = useSelection('notes', selectedNote, 4)
  const [compareReady, setCompareReady] = useState(false)
  const [favoriteItems, setFavoriteItems] = useState<Perfume[]>([])
  const [favoritesError, setFavoritesError] = useState(false)
  const [user, setUser] = useState<AuthUser | null>(null)
  const [userRole, setUserRole] = useState('')
  const [inventoryOpen, setInventoryOpen] = useState(false)
  const [ordersOpen, setOrdersOpen] = useState(false)
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)
  const [orders, setOrders] = useState<Order[]>([])
  const [orderMessage, setOrderMessage] = useState('')
  const [authMode, setAuthMode] = useState<'login' | 'register' | null>(null)
  const [authEmail, setAuthEmail] = useState('')
  const [authPassword, setAuthPassword] = useState('')
  const [authName, setAuthName] = useState('')
  const [authError, setAuthError] = useState('')
  const [offers, setOffers] = useState<Record<string, Perfume['offers']>>({})
  const [selectedPerfume, setSelectedPerfume] = useState<Perfume | null>(null)
  const [routeError, setRouteError] = useState(false)
  const [compare, setCompare] = useState<Perfume[]>([])
  const [compareOpen, setCompareOpen] = useState(false)
  const [favorites, setFavorites] = useState<Set<string>>(new Set())
  const [favoritesOpen, setFavoritesOpen] = useState(false)
  const [reviews, setReviews] = useState<Review[]>([])
  const [reviewRating, setReviewRating] = useState(5)
  const [reviewText, setReviewText] = useState('')
  const [reviewError, setReviewError] = useState('')
  const [reviewSubmitting, setReviewSubmitting] = useState(false)
  useEffect(() => {
    const updateHeader = () => setHeaderDark(window.scrollY < (document.getElementById('hero')?.offsetHeight ?? window.innerHeight) - 80)
    window.addEventListener('scroll', updateHeader, { passive: true })
    window.addEventListener('resize', updateHeader)
    return () => { window.removeEventListener('scroll', updateHeader); window.removeEventListener('resize', updateHeader) }
  }, [])
  useEffect(() => {
    const hero = document.getElementById('hero')
    const video = videoRef.current
    if (!hero || !video) return
    let heroVisible = true
    const updatePlayback = () => {
      if (heroVisible && !document.hidden) void video.play().catch(() => undefined)
      else video.pause()
    }
    const observer = new IntersectionObserver(([entry]) => {
      heroVisible = entry.isIntersecting
      updatePlayback()
    })
    observer.observe(hero)
    document.addEventListener('visibilitychange', updatePlayback)
    return () => { observer.disconnect(); document.removeEventListener('visibilitychange', updatePlayback) }
  }, [routeId])
  useEffect(() => {
    const updateRoute = () => {
      const id = window.location.hash.match(/^#\/perfume\/([^/]+)$/)?.[1] ?? null
      setRouteId(id)
      setReviews([])
      setReviewText('')
      setReviewRating(5)
      setReviewError('')
      if (id) setVideoPlaying(false)
      setRouteError(false)
      setSelectedNote(null)
      if (!id) setSelectedPerfume(null)
    }
    window.addEventListener('hashchange', updateRoute)
    return () => window.removeEventListener('hashchange', updateRoute)
  }, [])
  useEffect(() => {
    if (!routeId) return
    let active = true
    getPerfume(routeId).then((detail) => {
      if (!active) return
      setSelectedPerfume(detail)
      setOffers((current) => ({ ...current, [routeId]: detail.offers ?? [] }))
      setRouteError(false)
    }).catch(() => { if (active) { setSelectedPerfume(null); setRouteError(true) } })
    return () => { active = false }
  }, [routeId])


  useEffect(() => {
    const controller = new AbortController()
    const timer = window.setTimeout(() => setIntroVisible(false), 1900)
    let saved: string[] = []
    try {
      const ids = JSON.parse(localStorage.getItem('mp_compare_react') || '[]')
      if (Array.isArray(ids)) saved = ids.slice(0, 5).map(String)
    } catch { saved = [] }
    getByIds(saved, controller.signal).then((items) => {
      if (!controller.signal.aborted) {
        setCompare((current) => current.length ? current : items)
        setCompareReady(true)
      }
    }).catch(() => undefined)
    return () => { controller.abort(); window.clearTimeout(timer) }
  }, [])
  useEffect(() => {
    if (compareReady) localStorage.setItem('mp_compare_react', JSON.stringify(compare.map((item) => String(item.id))))
  }, [compare, compareReady])
  useEffect(() => {
    if (!favoritesOpen) return
    const controller = new AbortController()
    getByIds([...favorites], controller.signal).then((items) => {
      if (!controller.signal.aborted) { setFavoritesError(false); setFavoriteItems(items) }
    }).catch(() => { if (!controller.signal.aborted) setFavoritesError(true) })
    return () => controller.abort()
  }, [favoritesOpen, favorites])
  useEffect(() => { if (isAuthenticated()) apiRequest<{ role: string }>('/api/v1/users/me').then((profile) => { if (isAuthenticated()) setUserRole(profile.role) }).catch(() => { logout(); setUserRole('') }) }, [])

  useEffect(() => {
    if (routeId) return
    const missing = visible.map((item) => String(item.id)).filter((id) => !offers[id])
    if (!missing.length) return
    const controller = new AbortController()
    const timer = window.setTimeout(async () => {
      try {
        const batch = await getCatalogOffers(missing.slice(0, 100), controller.signal)
        if (!controller.signal.aborted) setOffers((current) => ({ ...batch, ...current }))
      } catch {
        // При следующем изменении выдачи повторим запрос без записи пустых цен в кеш.
      }
    }, 100)
    return () => {
      window.clearTimeout(timer)
      controller.abort()
    }
  }, [visible, routeId, offers])

  useEffect(() => {
    if (routeId) { window.scrollTo(0, 0); return }
    const anchor = window.location.hash.slice(1)
    if (['catalog', 'finder', 'hero'].includes(anchor)) window.requestAnimationFrame(() => document.getElementById(anchor)?.scrollIntoView())
  }, [routeId])
  useEffect(() => { document.title = routeId && selectedPerfume && String(selectedPerfume.id) === routeId ? `${selectedPerfume.name} — Maison Parfums` : 'Maison Parfums — каталог ароматов' }, [routeId, selectedPerfume])

  const reset = () => { setPage(0); setQuery(''); setGender('Все'); setSelectedFilters({}); setFilterRevision((value) => value + 1); setSimilarId(null); setSort('popular') }
  const toggleFilter = (key: FilterKey, value: string) => {
    setPage(0)
    setSelectedFilters((current) => {
      const values = current[key] ?? []
      return { ...current, [key]: values.includes(value) ? values.filter((item) => item !== value) : [...values, value] }
    })
  }
  const toggleCompare = (perfume: Perfume) => setCompare((current) => current.some((item) => item.id === perfume.id) ? current.filter((item) => item.id !== perfume.id) : current.length < 5 ? [...current, perfume] : current)
  const showSimilar = (perfume: Perfume) => { setPage(0); setSelectedFilters({}); setFilterRevision((value) => value + 1); setGender('Все'); setQuery(''); setSimilarId(String(perfume.id)); document.getElementById('catalog')?.scrollIntoView({ behavior: 'smooth' }) }
  const toggleFavorite = async (perfume: Perfume) => {
    if (!isAuthenticated()) { setAuthMode('login'); return }
    const key = String(perfume.id)
    try { if (favorites.has(key)) { await removeFavorite(perfume.id); setFavorites((current) => new Set([...current].filter((id) => id !== key))) } else { await addFavorite(perfume.id); setFavorites((current) => new Set(current).add(key)) } } catch { setAuthError('Не удалось обновить избранное') }
  }
  useEffect(() => {
    if (!routeId) return
    let active = true
    getReviews(routeId).then((result) => {
      if (active) setReviews(result.reviews)
    }).catch(() => { if (active) setReviewError('Не удалось загрузить отзывы.') })
    return () => { active = false }
  }, [routeId])
  const submitReview = async () => {
    if (!selectedPerfume || reviewSubmitting) return
    if (!isAuthenticated()) { setAuthMode('login'); return }
    if (reviewText.trim().length < 5) { setReviewError('Напишите хотя бы 5 символов.'); return }
    setReviewError('')
    setReviewSubmitting(true)
    try { const review = await createReview(selectedPerfume.id, reviewRating, reviewText.trim()); setReviews((current) => [review, ...current]); setReviewText('') } catch { setReviewError('Не удалось отправить отзыв. Попробуйте ещё раз.') } finally { setReviewSubmitting(false) }
  }
  const showOrders = async () => {
    if (!isAuthenticated()) { setAuthMode('login'); return }
    setOrdersOpen(true)
    try { setOrders(await getOrders()); setOrderMessage('') } catch { setOrderMessage('Не удалось загрузить заказы') }
  }
  const orderSelected = async () => {
    if (!selectedPerfume || !isAuthenticated()) { setAuthMode('login'); return }
    const perfumeId = Number(selectedPerfume.id)
    setOrderMessage('')
    try {
      const created = await createOrder(perfumeId, 1)
      setOrders((current) => [created, ...current])
      setOrderMessage(`Заказ №${created.id} создан. Сумма: ${created.totalAmount.toLocaleString('ru-RU')} ₽`)
      setOrdersOpen(true)
      window.location.hash = '#catalog'
      void getPerfume(perfumeId).then((updated) => {
        setPerfumes((current) => current.map((perfume) => Number(perfume.id) === perfumeId ? updated : perfume))
        setSelectedPerfume((current) => current && Number(current.id) === perfumeId ? updated : current)
      }).catch(() => undefined)
    } catch (reason) { setOrderMessage(reason instanceof Error ? reason.message : 'Не удалось создать заказ'); setOrdersOpen(true) }
  }
  useEffect(() => { if (user || isAuthenticated()) getFavorites().then((items) => { if (isAuthenticated()) setFavorites(new Set(items.map((item) => String(item.id)))) }).catch(() => undefined) }, [user])
  const signOut = () => {
    logout()
    setUser(null)
    setUserRole('')
    setFavorites(new Set())
    setOrders([])
    setInventoryOpen(false)
    setOrdersOpen(false)
    setFavoritesOpen(false)
    setMobileMenuOpen(false)
    setAuthPassword('')
  }
  const updateStockFromInventory = useCallback((items: InventoryItem[]) => {
    const stockById = new Map(items.map((item) => [item.perfumeId, item]))
    setPerfumes((current) => current.map((perfume) => {
      const item = stockById.get(Number(perfume.id))
      return item ? { ...perfume, stock: item.totalAvailable, available: !item.isStopListed } : perfume
    }))
    setSelectedPerfume((current) => {
      const item = current && stockById.get(Number(current.id))
      return current && item ? { ...current, stock: item.totalAvailable, available: !item.isStopListed } : current
    })
  }, [setPerfumes])
  const loadMore = () => setPage((value) => value + 1)
  const submitAuth = async (event: FormEvent) => {
    event.preventDefault(); setAuthError('')
    try {
      const result = authMode === 'register' ? await register({ email: authEmail, password: authPassword, displayName: authName }) : await login({ email: authEmail, password: authPassword })
      setUser(result); setUserRole(result.role); setAuthMode(null)
    } catch (reason) { setAuthError(reason instanceof Error ? reason.message : 'Не удалось выполнить запрос') }
  }

  return <>
    {introVisible && <div className="intro"><div className="intro__word">{'Maison Parfums'.split('').map((letter, index) => <span key={`${letter}-${index}`} style={{ animationDelay: `${index * 45}ms` }}>{letter === ' ' ? '\u00a0' : letter}</span>)}</div><div className="intro__line" /></div>}
    <header className={routeId || !headerDark ? 'header solid' : 'header on-dark'}>
      <button className="mobile-menu-toggle" type="button" aria-label="Открыть меню" aria-expanded={mobileMenuOpen} onClick={() => setMobileMenuOpen((open) => !open)}>☰</button>
      <nav className="header__left"><a href="#catalog">Каталог</a><a href="#finder">Подбор</a>{isAuthenticated() && <button className="auth-link" type="button" onClick={() => void showOrders()}>Заказы</button>}{['MANAGER', 'ADMIN'].includes(userRole) && <button className="auth-link" type="button" onClick={() => setInventoryOpen(true)}>Склад</button>}</nav>
      <a className="logo" href="#hero">Maison Parfums</a>
      {mobileMenuOpen && <nav className="mobile-menu"><a href="#catalog" onClick={() => setMobileMenuOpen(false)}>Каталог</a><a href="#finder" onClick={() => setMobileMenuOpen(false)}>Подбор</a>{isAuthenticated() && <button type="button" onClick={() => { setMobileMenuOpen(false); void showOrders() }}>Заказы</button>}{['MANAGER', 'ADMIN'].includes(userRole) && <button type="button" onClick={() => { setMobileMenuOpen(false); setInventoryOpen(true) }}>Склад</button>}</nav>}
      <div className="header__right"><button className="compare-btn" type="button" aria-label="Сравнение" onClick={() => setCompareOpen(true)}>⇅<span className="compare-count">{compare.length}</span></button><button className="compare-btn" type="button" aria-label="Избранное" onClick={() => { if (!isAuthenticated()) setAuthMode('login'); else { setFavoriteItems([]); setFavoritesError(false); setFavoritesOpen(true) } }}>♡<span className="compare-count">{favorites.size}</span></button>{user || isAuthenticated() ? <button className="auth-link" type="button" onClick={signOut}>Выйти</button> : <button className="auth-link" type="button" onClick={() => setAuthMode('login')}>Войти</button>}</div>
    </header>

    <main className={routeId ? 'perfume-page' : undefined}>
      {routeId ? selectedPerfume && String(selectedPerfume.id) === routeId ? <PerfumePage perfume={selectedPerfume} offers={offers[routeId] ?? []} related={related} reviews={reviews} reviewRating={reviewRating} reviewText={reviewText} reviewError={reviewError} reviewSubmitting={reviewSubmitting} isFavorite={favorites.has(routeId)} isCompared={compare.some((item) => item.id === selectedPerfume.id)} onNote={setSelectedNote} onFavorite={() => void toggleFavorite(selectedPerfume)} onCompare={() => toggleCompare(selectedPerfume)} onReviewRating={setReviewRating} onReviewText={setReviewText} onSubmitReview={() => void submitReview()} onOrder={() => void orderSelected()} /> : routeError ? <div className="perfume-page__loading"><h1>Не удалось открыть аромат</h1><p>Проверьте ссылку или вернитесь к каталогу.</p><a className="btn btn--ghost" href="#catalog">Вернуться в каталог</a></div> : <div className="perfume-page__loading">Загружаем аромат…</div> : <>
      <section className="hero" id="hero">
        <div className={videoPlaying ? 'hero__fallback is-hidden' : 'hero__fallback'}><PerfumeImage src="https://fimgs.net/mdimg/perfume/375x500.31623.jpg" alt="By the Fireplace" /></div>
        <video ref={videoRef} className={videoPlaying ? 'hero__video is-playing' : 'hero__video'} autoPlay muted loop playsInline preload="metadata" aria-hidden="true" onPlaying={() => setVideoPlaying(true)} onError={() => setVideoPlaying(false)}><source src={`${import.meta.env.BASE_URL}video/fireplace.mp4`} type="video/mp4" /></video>
        <div className="hero__shade" />
        <div className="hero__vignette" />
        <div className="hero__center"><h1 className="hero__logo">Maison Parfums</h1><p className="hero__tagline">Выбери лучший парфюм</p></div>
        <a className="hero__scroll" href="#finder"><span className="hero__scroll-label">Подобрать парфюм</span><span className="hero__arrow">↓</span></a>
      </section>

      <div className="marquee"><div className="marquee__inner"><span>Аромат — это память, которую можно носить</span><b>Maison Parfums · Maison Parfums · </b><span>Найдите свой характер</span></div></div>

      <section className="finder" id="finder"><div className="section">
        <div className="section-head"><div><div className="kicker">Подбор аромата</div><h2 className="h2">Найдите <em>свой</em> аромат</h2></div><p className="lead">Отметьте, что вам нравится, — и мы покажем подходящие ароматы.</p></div>
        {import.meta.env.VITE_COLLEGE_DEMO === 'true' && <p className="lead">Учебный магазин · цены Maison Parfums и складские остатки демонстрационные.</p>}
        <label className="search"><span aria-hidden="true">⌕</span><input type="search" value={query} onChange={(event) => { setPage(0); setQuery(event.target.value) }} placeholder="Название аромата или бренда…" /></label>
        <div className="filters" key={filterRevision}>
          <div className="filter"><div className="filter__label">Пол</div><div className="chips">{['Все', 'Мужской', 'Женский', 'Унисекс'].map((option) => <button key={option} type="button" className={gender === option ? 'chip on' : 'chip'} onClick={() => { setPage(0); setGender(option) }}>{option}</button>)}</div></div>
          {FILTER_GROUPS.map((group) => <div className="filter" key={group.key}><div className="filter__label">{group.label}<small>можно несколько</small></div><div className="chips">{group.options.map(([value, label]) => <button key={value} type="button" className={selectedFilters[group.key]?.includes(value) ? 'chip on' : 'chip'} onClick={() => toggleFilter(group.key, value)}>{label}</button>)}</div></div>)}
          <TagFilterInput label="Ноты" hint="все выбранные" placeholder="Например: ваниль, роза, кофе…" options={noteOptions} selected={selectedFilters.notes ?? []} onAdd={(note) => toggleFilter('notes', note)} onRemove={(note) => toggleFilter('notes', note)} />
          <TagFilterInput label="Тип аромата" hint="можно несколько" placeholder="Поиск типа аромата…" options={families} maxSuggestions={families.length} selected={selectedFilters.family ?? []} onAdd={(family) => toggleFilter('family', family)} onRemove={(family) => toggleFilter('family', family)} />
          <TagFilterInput label="Бренд" hint={`${brands.length} брендов`} placeholder="Поиск бренда: Dior, Tom Ford…" options={brands} selected={selectedFilters.brands ?? []} onAdd={(brand) => toggleFilter('brands', brand)} onRemove={(brand) => toggleFilter('brands', brand)} />
          <TagFilterInput label="Исключить ноты" hint="без этих нот" placeholder="Например: уд, пачули…" options={noteOptions} selected={selectedFilters.exclude ?? []} onAdd={(note) => toggleFilter('exclude', note)} onRemove={(note) => toggleFilter('exclude', note)} exclude />
        </div>
        <div className="finder__actions"><span className="finder__count">Подходит: {total} {aromaWord(total)}</span><button className="btn btn--ghost" type="button" onClick={reset}>Сбросить</button><a className="btn" href="#catalog">Найти</a></div>
      </div></section>

      <section id="catalog"><div className="section"><div className="section-head"><div><div className="kicker">Каталог · {total} {aromaWord(total)}</div><h2 className="h2">{similarId ? <>Похожие <em>ароматы</em></> : <>Все <em>ароматы</em></>}</h2>{similarId && <button className="auth-link" type="button" onClick={reset}>Показать все</button>}</div><select className="select" value={sort} onChange={(event) => { setPage(0); setSort(event.target.value) }} aria-label="Сортировка"><option value="popular">По популярности</option><option value="new">Сначала новые</option><option value="old">Сначала классика</option><option value="lon">По стойкости</option><option value="name">По названию А–Я</option></select></div>
        {optionsError && <p className="lead">Подсказки фильтров недоступны. Обновите страницу.</p>}
        {loading && page === 0 && <p className="lead">Загружаем коллекцию…</p>}
        {!loading && loadError && <div className="empty"><div className="h2">Каталог временно <em>недоступен</em></div><p className="lead">{loadError}</p><button className="btn btn--ghost" type="button" onClick={() => window.location.reload()}>Повторить</button></div>}
        {!loading && !loadError && total === 0 && <div className="empty"><div className="h2">Ничего не <em>нашлось</em></div><p className="lead">Попробуйте убрать часть фильтров.</p><button className="btn btn--ghost" type="button" onClick={reset}>Сбросить фильтры</button></div>}
        {(!loading || page > 0) && total > 0 && (!loadError || page > 0) && <><div className="grid">{visible.map((perfume) => { const bestOffer = bestAvailableOffer(offers[String(perfume.id)] ?? []); const inCompare = compare.some((item) => item.id === perfume.id); return <article className="card vis" data-id={perfume.id} key={perfume.id}><a className="card__media card__media-button" href={`#/perfume/${perfume.id}`} onClick={() => setSelectedPerfume(perfume)}><PerfumeImage src={perfume.imageUrl} alt={`${perfume.name} — ${perfume.brand}`} lazy /><span className="card__year">{perfume.popularityRank && <strong>№{perfume.popularityRank} </strong>}{perfume.year}</span></a><button className={inCompare ? 'card__cmp is-active' : 'card__cmp'} type="button" aria-label="Добавить в сравнение" onClick={() => toggleCompare(perfume)}>⇅</button><div className="card__body"><div className="card__brand">{perfume.brand}</div><a className="card__name card__name-button" href={`#/perfume/${perfume.id}`} onClick={() => setSelectedPerfume(perfume)}>{perfume.name}</a><div className="card__short">{perfume.shortDescription || perfume.description}</div><div className="card__icons"><span className="ico">{perfume.gender}</span><span className="ico">{perfume.family}</span></div>{bestOffer && (bestOffer.demo || bestOffer.source === 'DEMO' ? <span className="card__price">от {bestOffer.price.toLocaleString('ru-RU')} ₽ · {bestOffer.volumeMl} мл · {bestOffer.storeName} · учебная цена</span> : <a className="card__price" href={bestOffer.productUrl} target="_blank" rel="noreferrer">от {bestOffer.price.toLocaleString('ru-RU')} {bestOffer.currency === 'RUB' ? '₽' : bestOffer.currency} · {bestOffer.volumeMl} мл · {bestOffer.storeName}{bestOffer.priceCondition ? ` · ${bestOffer.priceCondition}` : ''}{bestOffer.checkedAt ? ` · ${new Date(bestOffer.checkedAt).toLocaleDateString('ru-RU')}` : ''}</a>)}<div className="card__actions"><a href={`#/perfume/${perfume.id}`} onClick={() => setSelectedPerfume(perfume)}>Подробнее</a><button type="button" onClick={() => toggleCompare(perfume)}>{inCompare ? 'Убрать' : 'Сравнить'}</button><button type="button" onClick={() => showSimilar(perfume)}>Похожие</button></div></div></article> })}</div>{visible.length < total && !loadError && <div className="more-wrap"><button className="btn btn--ghost" type="button" disabled={loading} onClick={loadMore}>{loading ? 'Загрузка…' : 'Показать ещё'}</button></div>}</>}
      </div></section>
    </>}
    </main>

    <footer className="footer"><div className="footer__big">Maison<br />Parfums</div><div className="footer__row"><span>© 2026 Maison Parfums — каталог ароматов</span><span>Учебный проект. Демонстрационные цены не подтверждены магазинами.</span><span>Фото флаконов: Fragrantica.com</span></div></footer>
    {inventoryOpen && <InventoryPanel onPricesUpdated={() => setOffers({})} onClose={() => setInventoryOpen(false)} onStockUpdated={updateStockFromInventory} onOfferUpdated={async (id) => {
      const latest = await getOffers(id)
      setOffers((current) => ({ ...current, [String(id)]: latest }))
    }} onShopPriceUpdated={(id, price) => {
      setPerfumes((current) => current.map((perfume) => Number(perfume.id) === id ? { ...perfume, shopPrice: price, shopPriceDemo: false } : perfume))
      setSelectedPerfume((current) => current && Number(current.id) === id ? { ...current, shopPrice: price, shopPriceDemo: false } : current)
    }} />}
    {selectedNote && <div className="detail-overlay note-overlay" role="presentation" onClick={() => setSelectedNote(null)}><section className="compare-modal note-modal" onClick={(event) => event.stopPropagation()}><button className="auth-close" type="button" onClick={() => setSelectedNote(null)}>×</button><div className="kicker">Нота · {describeNote(selectedNote)?.[0] ?? 'Аромат'}</div><h2>{selectedNote}</h2><p>{describeNote(selectedNote)?.[1] ?? 'Описание этой ноты пока не добавлено.'}</p><p className="muted">Встречается в {examples?.total ?? '…'} ароматах каталога.</p><div className="note-examples">{examples?.items.map((perfume) => <button type="button" key={perfume.id} onClick={() => { setSelectedPerfume(perfume); setSelectedNote(null); window.location.hash = `#/perfume/${perfume.id}` }}>{perfume.name}<small>{perfume.brand}</small></button>)}</div><button className="btn" type="button" onClick={() => { setPage(0); setSelectedFilters({ notes: [selectedNote] }); setQuery(''); setGender('Все'); setSimilarId(null); setSelectedNote(null); window.location.hash = '#catalog' }}>Все ароматы с этой нотой</button></section></div>}
    {ordersOpen && <div className="detail-overlay orders-overlay" role="presentation" onClick={() => setOrdersOpen(false)}><section className="compare-modal" onClick={(event) => event.stopPropagation()}><button className="auth-close" type="button" onClick={() => setOrdersOpen(false)}>×</button><div className="kicker">Личный кабинет</div><h2>Мои заказы</h2>{orderMessage && <p role="status">{orderMessage}</p>}{orders.length ? <div className="reviews-list">{orders.map((order) => <article key={order.id}><strong>Заказ №{order.id} · {order.totalAmount.toLocaleString('ru-RU')} ₽</strong><span>Статус: {orderStatusLabel(order.status)}</span><p>{order.items.map((item) => `${item.brand} ${item.perfumeName} × ${item.quantity}`).join(', ')}</p></article>)}</div> : <p className="muted">Заказов пока нет.</p>}</section></div>}
    {compareOpen && <div className="detail-overlay" role="presentation" onClick={() => setCompareOpen(false)}><section className="compare-modal" onClick={(event) => event.stopPropagation()}><button className="auth-close" type="button" onClick={() => setCompareOpen(false)}>×</button><div className="kicker">Сравнение</div><h2>Выбранные ароматы</h2>{compare.length === 0 ? <p className="muted">Добавьте до пяти ароматов кнопкой «Сравнить».</p> : <div className="compare-grid">{compare.map((perfume) => <article key={perfume.id}><PerfumeImage src={perfume.imageUrl} alt={`${perfume.name} — ${perfume.brand}`} /><strong>{perfume.name}</strong><span>{perfume.brand}</span><span>{perfume.gender} · {perfume.family}</span><button className="btn btn--ghost" type="button" onClick={() => setCompare((items) => items.filter((item) => item.id !== perfume.id))}>Убрать</button></article>)}</div>}<CompareDetails perfumes={compare} /></section></div>}
    {favoritesOpen && <div className="detail-overlay" role="presentation" onClick={() => setFavoritesOpen(false)}><section className="compare-modal" onClick={(event) => event.stopPropagation()}><button className="auth-close" type="button" onClick={() => setFavoritesOpen(false)}>×</button><div className="kicker">Коллекция</div><h2>Избранное</h2>{favoritesError ? <p>Не удалось загрузить избранное.</p> : favorites.size === 0 ? <p className="muted">Вы пока не добавили ароматы в избранное.</p> : <div className="compare-grid favorites-grid">{favoriteItems.map((perfume) => <article key={perfume.id}><PerfumeImage src={perfume.imageUrl} alt={`${perfume.name} — ${perfume.brand}`} /><strong>{perfume.name}</strong><span>{perfume.brand}</span><button className="btn btn--ghost" type="button" onClick={() => toggleFavorite(perfume)}>Убрать</button></article>)}</div>}</section></div>}
    {authMode && <div className="auth-overlay" role="presentation" onClick={() => setAuthMode(null)}><form className="auth-modal" onSubmit={submitAuth} onClick={(event) => event.stopPropagation()}><button className="auth-close" type="button" onClick={() => setAuthMode(null)}>×</button><div className="kicker">Maison Parfums</div><h2>{authMode === 'login' ? 'Вход' : 'Регистрация'}</h2>{authMode === 'register' && <input required value={authName} onChange={(event) => setAuthName(event.target.value)} placeholder="Имя" /> }<input required type="email" value={authEmail} onChange={(event) => setAuthEmail(event.target.value)} placeholder="Email" /><input required minLength={8} type="password" value={authPassword} onChange={(event) => setAuthPassword(event.target.value)} placeholder="Пароль от 8 символов" />{authError && <p className="auth-error">{authError}</p>}<button className="btn" type="submit">{authMode === 'login' ? 'Войти' : 'Создать аккаунт'}</button><button className="auth-switch" type="button" onClick={() => { setAuthMode(authMode === 'login' ? 'register' : 'login'); setAuthError('') }}>{authMode === 'login' ? 'Нет аккаунта? Зарегистрироваться' : 'Уже есть аккаунт? Войти'}</button></form></div>}
  </>
}

export default App
