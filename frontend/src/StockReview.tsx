import { useMemo, useState } from 'react'
import type { HotRecommendation, InventoryBatch, InventoryItem } from './api/inventoryApi'
import { batchStatus, restockPlan } from './stockCalculations'

type Props = { batches: InventoryBatch[]; inventory: InventoryItem[]; hot: HotRecommendation[] }
const pageSize = 25

function remaining(batch: InventoryBatch) {
  const days = batch.daysUntilExpiration
  if (!batch.quantityAvailable) return 'Израсходована'
  if (days < 0) return `Просрочено на ${-days} дн.`
  return days === 0 ? 'До конца дня' : `Осталось ${days} дн.`
}

function Pager({ count, page, change }: { count: number; page: number; change: (page: number) => void }) {
  if (!count) return <p className="muted">Нет подходящих записей.</p>
  if (count <= pageSize) return null
  return <div className="stock-pages">
    <button type="button" disabled={!page} onClick={() => change(page - 1)}>Назад</button>
    <span aria-live="polite">{page * pageSize + 1}–{Math.min(count, (page + 1) * pageSize)} из {count}</span>
    <button type="button" disabled={(page + 1) * pageSize >= count} onClick={() => change(page + 1)}>Далее</button>
  </div>
}

function currentPage(page: number, count: number) {
  return Math.max(0, Math.min(page, Math.ceil(count / pageSize) - 1))
}

export default function StockReview({ batches, inventory, hot }: Props) {
  const [filter, setFilter] = useState('all')
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)
  const [target, setTarget] = useState('5')
  const [query, setQuery] = useState('')
  const [planPage, setPlanPage] = useState(0)
  const sorted = useMemo(() => [...batches].sort((a, b) =>
    Number(!a.quantityAvailable) - Number(!b.quantityAvailable) ||
    a.daysUntilExpiration - b.daysUntilExpiration || a.batchId - b.batchId), [batches])
  const expired = sorted.filter(item => batchStatus(item) === 'expired')
  const soon = sorted.filter(item => batchStatus(item) === 'soon')
  const needle = search.trim().toLowerCase()
  const matches = sorted.filter(item => (filter === 'all' || batchStatus(item) === filter) &&
    `${item.brand} ${item.perfumeName} ${item.deliveryNumber} ${item.batchId}`.toLowerCase().includes(needle))
  const index = currentPage(page, matches.length)
  const plan = useMemo(() => restockPlan(inventory, Number(target)), [inventory, target])
  const needed = plan.filter(item => `${item.brand} ${item.perfumeName}`.toLowerCase().includes(query.trim().toLowerCase()))
  const planIndex = currentPage(planPage, needed.length)
  const valid = Number.isSafeInteger(Number(target)) && Number(target) > 0

  return <div className="stock-review">
    <h3>Партии и сроки годности</h3>
    {expired.length > 0 && <p className="stock-warning" role="alert">
      Просрочено партий — {expired.length}. Исключено из продажи — {expired.reduce((n, item) => n + item.quantityAvailable, 0)} шт.
    </p>}
    <div className="stock-pages">
      {[['all', 'Все', sorted.length], ['expired', 'Просрочены', expired.length], ['soon', 'Истекают в течение 30 дней', soon.length], ['empty', 'Израсходованы', sorted.length - sorted.filter(item => item.quantityAvailable).length]].map(([key, label, count]) =>
        <button type="button" key={key} aria-pressed={filter === key} onClick={() => { setFilter(String(key)); setPage(0) }}>{label} · {count}</button>)}
    </div>
    <label className="inventory-search">Поиск по партиям<input type="search" placeholder="Аромат, бренд, номер партии или поставки" value={search} onChange={event => { setSearch(event.target.value); setPage(0) }} /></label>
    {matches.length > 0 && <div className="inventory-table"><table>
      <thead><tr><th>Аромат и поставка</th><th>Остаток</th><th>Срок годности</th></tr></thead>
      <tbody>{matches.slice(index * pageSize, (index + 1) * pageSize).map(item =>
        <tr key={item.batchId} data-state={batchStatus(item)}>
          <td>{item.brand} · {item.perfumeName}<small>Партия №{item.batchId} · {item.deliveryNumber}</small></td>
          <td>{item.quantityAvailable} шт.</td>
          <td>{item.expiresAt.split('-').reverse().join('.')}<small>{remaining(item)}</small></td>
        </tr>)}</tbody>
    </table></div>}
    <Pager count={matches.length} page={index} change={setPage} />

    <details>
      <summary>Пополнение склада{valid && ` · ${plan.length}`}</summary>
      <p className="muted">Для каждого аромата из нормы вычитается годный остаток. Показаны только позиции с нехваткой.</p>
      <label className="inventory-search">Норма на аромат, шт.<input type="number" min="1" step="1" value={target} onChange={event => { setTarget(event.target.value); setPlanPage(0) }} /></label>
      {!valid ? <p role="status">Введите целое число от 1.</p> : <>
        <label className="inventory-search">Поиск по пополнению<input type="search" value={query} onChange={event => { setQuery(event.target.value); setPlanPage(0) }} placeholder="Название или бренд" /></label>
        {needed.length > 0 && <div className="inventory-table"><table>
          <thead><tr><th>Аромат</th><th>Годно, шт.</th><th>Заказать, шт.</th></tr></thead>
          <tbody>{needed.slice(planIndex * pageSize, (planIndex + 1) * pageSize).map(item =>
            <tr key={item.perfumeId}><td>{item.brand} · {item.perfumeName}</td><td>{item.totalAvailable}</td><td><strong>{item.needed}</strong></td></tr>)}</tbody>
        </table></div>}
        <Pager count={needed.length} page={planIndex} change={setPlanPage} />
      </>}
    </details>
    <details>
      <summary>Горячие предложения</summary>
      <p className="muted">Первые 10 ароматов по приоритету продажи. Чем ближе срок и больше запас, тем выше приоритет.</p>
      {hot.length ? <ol>{hot.slice(0, 10).map(item =>
        <li key={item.perfumeId}>{item.brand} · {item.perfumeName}<small>{item.reason} · Приоритет {item.priority.toLocaleString('ru-RU')}</small></li>)}</ol>
        : <p>Нет доступных ароматов.</p>}
    </details>
  </div>
}
