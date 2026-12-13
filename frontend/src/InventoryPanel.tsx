import StockReview from './StockReview'
import { useCallback, useEffect, useState } from 'react'
import { createDelivery, getBatches, getHotRecommendations, getInventory, getMovements, getStopList, type InventoryBatch, type HotRecommendation, type InventoryItem, type InventoryMovement, type StopListItem } from './api/inventoryApi'
import { createOffer, getPriceSyncRuns, syncPrices, type PriceSyncRun } from './api/offerApi'
import { updateShopPrice } from './api/perfumeApi'
import { getOrders, orderStatusLabel, updateOrderStatus, type Order } from './api/orderApi'

export default function InventoryPanel({ onClose, onShopPriceUpdated, onStockUpdated, onPricesUpdated, onOfferUpdated }: { onClose: () => void; onShopPriceUpdated: (perfumeId: number, price: number) => void; onStockUpdated: (items: InventoryItem[]) => void; onPricesUpdated: () => void; onOfferUpdated: (perfumeId: number) => Promise<void> }) {
  const [inventory, setInventory] = useState<InventoryItem[]>([])
  const [batches, setBatches] = useState<InventoryBatch[]>([])
  const [hot, setHot] = useState<HotRecommendation[]>([])
  const [stopList, setStopList] = useState<StopListItem[]>([])
  const [movements, setMovements] = useState<InventoryMovement[]>([])
  const [orders, setOrders] = useState<Order[]>([])
  const [orderMessage, setOrderMessage] = useState('')
  const [updatingOrderId, setUpdatingOrderId] = useState<number | null>(null)
  const [error, setError] = useState('')
  const [deliveryMessage, setDeliveryMessage] = useState('')
  const [perfumeId, setPerfumeId] = useState(0)
  const [supplierId, setSupplierId] = useState(1)
  const [quantity, setQuantity] = useState(1)
  const [unitCost, setUnitCost] = useState(1)
  const [shelfLifeDays, setShelfLifeDays] = useState(365)
  const [deliveryNumber, setDeliveryNumber] = useState('')
  const [offerPerfumeId, setOfferPerfumeId] = useState(0)
  const [storeId, setStoreId] = useState(1)
  const [volumeMl, setVolumeMl] = useState(100)
  const [price, setPrice] = useState(1000)
  const [productUrl, setProductUrl] = useState('')
  const [priceCondition, setPriceCondition] = useState('')
  const [offerMessage, setOfferMessage] = useState('')
  const [shopPricePerfumeId, setShopPricePerfumeId] = useState(0)
  const [shopPrice, setShopPrice] = useState(1000)
  const [shopPriceMessage, setShopPriceMessage] = useState('')
  const [syncMessage, setSyncMessage] = useState('')
  const [syncing, setSyncing] = useState(false)
  const [syncRuns, setSyncRuns] = useState<PriceSyncRun[]>([])
  const [showInventoryTable, setShowInventoryTable] = useState(false)
  const [stockSearch, setStockSearch] = useState('')

  const matchingStock = inventory.filter((item) => item.totalAvailable > 0
    && `${item.brand} ${item.perfumeName}`.toLocaleLowerCase('ru-RU').includes(stockSearch.toLocaleLowerCase('ru-RU').trim()))
  const visibleStock = matchingStock.slice(0, 50)

  const refresh = useCallback(() => Promise.all([getInventory(), getBatches(), getHotRecommendations(), getStopList(), getMovements(), getPriceSyncRuns(), getOrders()])
    .then(([stock, lots, recommendations, stopped, history, runs, allOrders]) => { setInventory(stock); setBatches(lots); setHot(recommendations); setStopList(stopped); setMovements(history); setSyncRuns(runs); setOrders(allOrders); onStockUpdated(stock) }), [onStockUpdated])

  useEffect(() => {
    refresh()
      .catch(() => setError('Не удалось получить данные склада. Войдите с ролью менеджера.'))
  }, [refresh])

  async function submitDelivery(event: React.FormEvent) {
    event.preventDefault()
    setDeliveryMessage('')
    try {
      const deliveredAt = new Intl.DateTimeFormat('sv-SE', {
        timeZone: 'Europe/Moscow', year: 'numeric', month: '2-digit', day: '2-digit',
      }).format(new Date())
      await createDelivery({ supplierId, deliveryNumber, deliveredAt, items: [{ perfumeId, quantity, unitCost, shelfLifeDays }] })
      setDeliveryMessage('Поставка сохранена, остатки обновлены.')
      setDeliveryNumber('')
      await refresh()
    } catch (reason) { setDeliveryMessage(reason instanceof Error ? reason.message : 'Не удалось сохранить поставку') }
  }

  async function submitOffer(event: React.FormEvent) {
    event.preventDefault()
    setOfferMessage('')
    try {
      await createOffer({ perfumeId: offerPerfumeId, storeId, volumeMl, price, currency: 'RUB', productUrl, priceCondition })
      setOfferMessage('Предложение магазина сохранено.')
      setProductUrl('')
      setPriceCondition('')
      try { await onOfferUpdated(offerPerfumeId) }
      catch { setOfferMessage('Предложение сохранено. Обновите страницу, чтобы увидеть новую цену.') }
    } catch (reason) { setOfferMessage(reason instanceof Error ? reason.message : 'Не удалось сохранить предложение') }
  }

  async function runPriceSync() {
    setSyncing(true)
    setSyncMessage('')
    try {
      const result = await syncPrices()
      if (result.configuredStores === 0) {
        setSyncMessage('Товарные фиды пока не настроены на сервере.')
      } else {
        const updated = result.stores.reduce((sum, store) => sum + store.updated, 0)
        if (updated) onPricesUpdated()
        const failed = result.stores.filter((store) => store.error)
        setSyncMessage(`Обновлено предложений: ${updated}. ${failed.length ? `Ошибок источников: ${failed.length}.` : 'Проверка завершена.'}`)
      }
      setSyncRuns(await getPriceSyncRuns())
    } catch (reason) { setSyncMessage(reason instanceof Error ? reason.message : 'Не удалось обновить цены') }
    finally { setSyncing(false) }
  }

  async function submitShopPrice(event: React.FormEvent) {
    event.preventDefault()
    setShopPriceMessage('')
    try {
      await updateShopPrice(shopPricePerfumeId, shopPrice)
      onShopPriceUpdated(shopPricePerfumeId, shopPrice)
      setShopPriceMessage('Цена Maison Parfums сохранена. Заказы будут использовать её.')
    } catch (reason) { setShopPriceMessage(reason instanceof Error ? reason.message : 'Не удалось сохранить цену') }
  }

  async function changeOrderStatus(orderId: number, status: 'CONFIRMED' | 'COMPLETED' | 'CANCELLED') {
    setUpdatingOrderId(orderId)
    setOrderMessage('')
    try {
      await updateOrderStatus(orderId, status)
      await refresh()
      setOrderMessage(`Статус заказа №${orderId} обновлён.`)
    } catch (reason) { setOrderMessage(reason instanceof Error ? reason.message : 'Не удалось обновить заказ') }
    finally { setUpdatingOrderId(null) }
  }

  return <div className="detail-overlay inventory-overlay" role="presentation" onClick={onClose}>
    <section className="inventory-panel" role="dialog" aria-modal="true" aria-label="Склад" onClick={(event) => event.stopPropagation()}>
      <button className="auth-close" type="button" onClick={onClose} aria-label="Закрыть">×</button>
      <div className="kicker">Управление запасами</div><h2>Склад Maison Parfums</h2>
      {error ? <p>{error}</p> : <>
        <div className="inventory-stats"><span>Ароматов на складе: <strong>{inventory.filter((item) => item.totalAvailable > 0).length}</strong></span><span>В стоп-листе: <strong>{stopList.length}</strong></span></div>
        <h3>Остатки</h3><button className="btn btn--ghost" type="button" aria-expanded={showInventoryTable} onClick={() => setShowInventoryTable((open) => !open)}>{showInventoryTable ? 'Скрыть список' : 'Показать список'}</button>
        {showInventoryTable && <><label className="inventory-search">Поиск по остаткам<input type="search" value={stockSearch} onChange={(event) => setStockSearch(event.target.value)} placeholder="Название или бренд" /></label><p className="muted">Показано {visibleStock.length} из {matchingStock.length}. Для остальных уточните поиск.</p><div className="inventory-table">{visibleStock.length ? <table><thead><tr><th>Аромат</th><th>Остаток</th><th>Партий</th><th>Ближайший срок</th></tr></thead><tbody>{visibleStock.map((item) => <tr key={item.perfumeId}><td>{item.brand} · {item.perfumeName}</td><td>{item.totalAvailable}</td><td>{item.batchCount}</td><td>{item.nearestExpiration ?? '—'}</td></tr>)}</tbody></table> : <p>{inventory.some((item) => item.totalAvailable > 0) ? 'По запросу ничего не найдено.' : 'Поставки пока не зарегистрированы.'}</p>}</div></>}
        <StockReview batches={batches} inventory={inventory} hot={hot} />
        <h3>Последние операции</h3>
        <p className="muted">Поставки увеличивают остаток, оформленные заказы уменьшают его. При отмене заказа товар возвращается на склад.</p>
        <div className="inventory-table">{movements.length ? <table><thead><tr><th>Дата</th><th>Операция</th><th>Аромат</th><th>Изменение</th></tr></thead><tbody>{movements.map((item, index) => <tr key={`${item.type}-${item.reference}-${item.perfumeId}-${index}`}><td>{new Date(item.happenedAt).toLocaleDateString('ru-RU')}</td><td>{item.type === 'DELIVERY' ? `Поставка ${item.reference}` : item.reference}</td><td>{item.brand} · {item.perfumeName}</td><td>{item.quantityChange > 0 ? '+' : ''}{item.quantityChange}</td></tr>)}</tbody></table> : <p>Операций пока нет.</p>}</div>
        <h3>Заказы</h3>
        <p className="muted">При отмене заказа товар возвращается в исходную партию.</p>
        <div className="inventory-table">{orders.length ? <table><thead><tr><th>Заказ</th><th>Состав</th><th>Сумма</th><th>Статус</th><th>Действие</th></tr></thead><tbody>{orders.slice(0, 20).map((order) => <tr key={order.id}><td>№{order.id}<br />{new Date(order.createdAt).toLocaleDateString('ru-RU')}</td><td>{order.items.map((item) => `${item.brand} ${item.perfumeName} × ${item.quantity}`).join(', ')}</td><td>{order.totalAmount.toLocaleString('ru-RU')} ₽</td><td>{orderStatusLabel(order.status)}</td><td>{order.status === 'NEW' && <button className="btn btn--ghost" type="button" disabled={updatingOrderId === order.id} onClick={() => void changeOrderStatus(order.id, 'CONFIRMED')}>Подтвердить</button>}{order.status === 'CONFIRMED' && <button className="btn btn--ghost" type="button" disabled={updatingOrderId === order.id} onClick={() => void changeOrderStatus(order.id, 'COMPLETED')}>Завершить</button>}{['NEW', 'CONFIRMED'].includes(order.status) && <button className="btn btn--ghost" type="button" disabled={updatingOrderId === order.id} onClick={() => void changeOrderStatus(order.id, 'CANCELLED')}>Отменить</button>}</td></tr>)}</tbody></table> : <p>Заказов пока нет.</p>}</div>
        {orders.length > 20 && <p className="muted">Показаны последние 20 заказов.</p>}
        {orderMessage && <p role="status">{orderMessage}</p>}
        <h3>Новая поставка</h3><form className="delivery-form" onSubmit={submitDelivery}>
          <label>Поставщик<select value={supplierId} onChange={(event) => setSupplierId(Number(event.target.value))}><option value={1}>Парфюм Логистик</option><option value={2}>Аромат Импорт</option></select></label>
          <label>Номер поставки<input required value={deliveryNumber} onChange={(event) => setDeliveryNumber(event.target.value)} placeholder="Например, MP-001" /></label>
          <label>Аромат<select required value={perfumeId} onChange={(event) => setPerfumeId(Number(event.target.value))}><option value={0} disabled>Выберите аромат</option>{inventory.map((item) => <option key={item.perfumeId} value={item.perfumeId}>{item.brand} · {item.perfumeName}</option>)}</select></label>
          <label>Количество<input required type="number" min="1" value={quantity} onChange={(event) => setQuantity(Number(event.target.value))} /></label>
          <label>Себестоимость, ₽<input required type="number" min="0.01" step="0.01" value={unitCost} onChange={(event) => setUnitCost(Number(event.target.value))} /></label>
          <label>Срок годности, дней<input required type="number" min="1" value={shelfLifeDays} onChange={(event) => setShelfLifeDays(Number(event.target.value))} /></label>
          <button className="btn" type="submit">Сохранить поставку</button>
        </form>{deliveryMessage && <p role="status">{deliveryMessage}</p>}
        <h3>Цена Maison Parfums</h3><form className="delivery-form" onSubmit={submitShopPrice}>
          <label>Аромат<select required value={shopPricePerfumeId} onChange={(event) => setShopPricePerfumeId(Number(event.target.value))}><option value={0} disabled>Выберите аромат</option>{inventory.map((item) => <option key={item.perfumeId} value={item.perfumeId}>{item.brand} · {item.perfumeName}</option>)}</select></label>
          <label>Цена для заказа, ₽<input required type="number" min="0.01" step="0.01" value={shopPrice} onChange={(event) => setShopPrice(Number(event.target.value))} /></label>
          <button className="btn" type="submit">Сохранить цену магазина</button>
        </form>{shopPriceMessage && <p role="status">{shopPriceMessage}</p>}
        <h3>Цена другого магазина для сравнения</h3><form className="delivery-form" onSubmit={submitOffer}>
          <label>Аромат<select required value={offerPerfumeId} onChange={(event) => setOfferPerfumeId(Number(event.target.value))}><option value={0} disabled>Выберите аромат</option>{inventory.map((item) => <option key={item.perfumeId} value={item.perfumeId}>{item.brand} · {item.perfumeName}</option>)}</select></label>
          <label>Магазин<select value={storeId} onChange={(event) => setStoreId(Number(event.target.value))}><option value={1}>Летуаль</option><option value={2}>Золотое яблоко</option><option value={3}>Рив Гош</option><option value={4}>Aroma-Butik</option><option value={5}>Randewoo</option></select></label>
          <label>Объём, мл<input required type="number" min="1" value={volumeMl} onChange={(event) => setVolumeMl(Number(event.target.value))} /></label>
          <label>Цена, ₽<input required type="number" min="0.01" step="0.01" value={price} onChange={(event) => setPrice(Number(event.target.value))} /></label>
          <label>Ссылка на товар<input required type="url" maxLength={500} value={productUrl} onChange={(event) => setProductUrl(event.target.value)} placeholder="https://…" /></label>
          <label>Условие цены, если есть<input maxLength={200} value={priceCondition} onChange={(event) => setPriceCondition(event.target.value)} placeholder="Например: по карте магазина" /></label>
          <button className="btn" type="submit">Добавить предложение</button>
        </form>{offerMessage && <p role="status">{offerMessage}</p>}
        <h3>Обновление цен из товарных фидов</h3>
        <p>Подключённые магазины проверяются ежедневно в 04:00 по Москве. Здесь можно запустить проверку вручную.</p>
        <button className="btn" type="button" onClick={runPriceSync} disabled={syncing}>{syncing ? 'Проверяем…' : 'Проверить цены'}</button>
        {syncMessage && <p role="status">{syncMessage}</p>}
        <h3>История проверок цен</h3>
        {syncRuns.length ? <div className="inventory-table"><table><thead><tr><th>Дата и время</th><th>Запуск</th><th>Источников</th><th>Обновлено</th><th>Ошибок</th></tr></thead><tbody>{syncRuns.map((run) => <tr key={run.id}><td>{new Date(run.startedAt).toLocaleString('ru-RU')}</td><td>{run.triggerType === 'SCHEDULED' ? 'По расписанию' : 'Вручную'}</td><td>{run.configuredStores}</td><td>{run.updatedOffers}</td><td>{run.failedStores}</td></tr>)}</tbody></table></div> : <p>Проверок пока не было.</p>}
      </>}
    </section>
  </div>
}
