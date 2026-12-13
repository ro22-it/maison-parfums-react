import type { Perfume } from './types/perfume'

const seasons: Record<string, string> = { w: 'Зима', s: 'Весна', u: 'Лето', a: 'Осень' }
const times: Record<string, string> = { d: 'День', n: 'Вечер' }
const occasions: Record<string, string> = { e: 'На каждый день', w: 'Работа', s: 'Учёба', d: 'Свидание', p: 'Вечеринка', o: 'Особый случай', g: 'Подарок' }
const longevity = ['', 'Очень слабая', 'Слабая', 'Средняя', 'Стойкая', 'Очень стойкая']
const sillage = ['', 'Интимный', 'Близкий', 'Умеренный', 'Сильный', 'Огромный']
const accordColors: [string, string][] = [
  ['ванил', '#efdcb6'], ['древес', '#8b6a4c'], ['сандал', '#c49a6c'], ['дымн', '#6e6a66'], ['табач', '#7a4f2c'],
  ['кожан', '#5a3b2a'], ['цитрус', '#f2d34f'], ['свеж', '#bfe3d9'], ['морск', '#5fa4c9'], ['водян', '#8cc5df'], ['озон', '#b3d7ea'],
  ['цветоч', '#f1a7bf'], ['розов', '#e2738f'], ['белые цветы', '#f5efe0'], ['туберо', '#f4ead2'], ['фиалк', '#9a7bb8'], ['ирис', '#b7a7cf'],
  ['пудров', '#e8d1d6'], ['мускус', '#e4dbd3'], ['сладк', '#e9a27c'], ['гурман', '#c98a5e'], ['карамел', '#c9874c'], ['медов', '#e1a83c'],
  ['кофе', '#5b3a26'], ['какао', '#6b4129'], ['шоколад', '#55311f'], ['фрукт', '#f08a5d'], ['ягод', '#b0304f'], ['вишн', '#8e1b34'],
  ['тёплый пряный', '#c45a2c'], ['свежий пряный', '#8fb878'], ['пряный', '#b9552f'], ['ароматич', '#7fa58a'], ['лаванд', '#9d8cc6'],
  ['зелён', '#6a9c4f'], ['мшист', '#5e6f3e'], ['мох', '#5e6f3e'], ['амбр', '#d1914a'], ['бальзам', '#a8693a'], ['удов', '#4b3426'],
  ['землист', '#6f5a3d'], ['пачули', '#6d5338'], ['альдегид', '#e9eef3'], ['мыльн', '#e3eef2'], ['минерал', '#a9aeb2'], ['металл', '#9aa3ab'],
  ['алкогол', '#a35a2a'], ['ром', '#8a4a25'], ['миндал', '#e7cfa6'], ['кокос', '#f3ece0'], ['сливоч', '#f3e6cf'], ['молоч', '#f4ece0'],
  ['чайн', '#9c8a4e'], ['солён', '#a7c4cc'], ['мятн', '#a6e0c8'], ['нероли', '#f7e6a5'], ['каштан', '#8b5a35'], ['ладан', '#9b8b77'],
  ['имбир', '#e0b04a'], ['животн', '#7b5a43'], ['тропич', '#f6a54a'], ['бархат', '#a38b78'], ['чист', '#eef3f5'], ['необыч', '#7c7f94'],
]

function accordColor(name: string) {
  return accordColors.find(([part]) => name.toLowerCase().includes(part))?.[1] ?? '#cbbfae'
}

function textOn(color: string) {
  const value = Number.parseInt(color.slice(1), 16)
  return ((value >> 16) * 299 + ((value >> 8) & 255) * 587 + (value & 255) * 114) / 1000 > 150 ? '#19110b' : '#fff'
}

function meter(value: number) {
  return <div className="meter" aria-label={`${value} из 5`}>{[1, 2, 3, 4, 5].map((level) => <i className={level <= value ? 'on' : ''} key={level} />)}</div>
}

export function ProfileSections({ perfume, onNote }: { perfume: Perfume; onNote: (name: string) => void }) {
  if (!perfume.notePyramid) return null
  const audience = perfume.gender === 'Мужской' ? 'Мужчинам' : perfume.gender === 'Женский' ? 'Девушкам и женщинам' : 'И мужчинам, и женщинам'
  const character = (perfume.sil ?? 0) >= 4 ? 'кто любит яркие ароматы' : (perfume.sil ?? 0) <= 2 ? 'кто любит ненавязчивые ароматы' : 'кто ценит баланс шлейфа'
  const mood = perfume.accords?.slice(0, 2).map((accord) => accord.name).join(' и ') ?? ''
  const seasonText = perfume.seasons?.map((value) => seasons[value].toLowerCase()).join(', ') ?? ''
  const timeText = perfume.times?.length === 2 ? 'днём и вечером' : perfume.times?.[0] === 'd' ? 'днём' : 'вечером'
  const useText = (perfume.sil ?? 0) >= 5 ? 'Достаточно 1–2 распылений на шею или запястья.' : (perfume.sil ?? 0) >= 4 ? 'Достаточно 2–3 распылений; в помещении лучше меньше.' : (perfume.lon ?? 0) <= 2 ? 'Можно нанести на одежду и взять маленький флакон с собой.' : 'Нанесите на шею, запястья и одежду.'
  const tiers = [
    ['Верхние ноты', perfume.notePyramid.top],
    [perfume.flatNotes ? 'Ноты композиции' : 'Ноты сердца', perfume.notePyramid.mid],
    ['Базовые ноты', perfume.notePyramid.base],
  ] as const
  return <>
    <section className="p-section"><div className="p-section__grid"><h2 className="p-section__title"><small>01</small>Об аромате</h2><p className="p-desc">{perfume.description || perfume.shortDescription}</p></div></section>
    {!!perfume.notes.length && <section className="p-section"><div className="p-section__grid"><h2 className="p-section__title"><small>02</small>{perfume.flatNotes ? 'Ноты композиции' : 'Пирамида нот'}</h2><div className="pyramid vis">{tiers.filter(([, notes]) => notes.length > 0).map(([label, notes]) => <div className="tier" key={label}><div className="tier__label">{label}</div><div className="tier__notes">{notes.map((note) => <span key={note}><button className="profile-note" type="button" onClick={() => onNote(note)}>{note}</button></span>)}</div></div>)}</div></div></section>}
    {!!perfume.accords?.length && <section className="p-section"><div className="p-section__grid"><h2 className="p-section__title"><small>03</small>Основные аккорды</h2><div className="accords">{perfume.accords?.map((accord) => { const color = accordColor(accord.name); return <div className="accord" key={accord.name}><div className="accord__bar" style={{ width: `${Math.max(20, accord.value)}%`, background: color, color: textOn(color) }}><span>{accord.name}</span></div></div> })}</div></div></section>}
    <section className="p-section"><div className="p-section__grid"><h2 className="p-section__title"><small>04</small>Характеристики</h2><div className="specs vis"><div className="spec"><small>Стойкость</small>{meter(perfume.lon ?? 0)}<div className="spec__val">{longevity[perfume.lon ?? 0] || '—'}</div></div><div className="spec"><small>Шлейф</small>{meter(perfume.sil ?? 0)}<div className="spec__val">{sillage[perfume.sil ?? 0] || '—'}</div></div><div className="spec"><small>Сезон</small><div className="chips">{perfume.seasons?.map((value) => <span className="chip" key={value}>{seasons[value]}</span>)}</div></div><div className="spec"><small>Время суток</small><div className="chips">{perfume.times?.map((value) => <span className="chip" key={value}>{times[value]}</span>)}</div></div><div className="spec"><small>Тип аромата</small><div className="spec__val">{perfume.family}</div></div>{!!perfume.occ?.length && <div className="spec"><small>Повод</small><div className="chips">{perfume.occ.map((value) => <span className="chip" key={value}>{occasions[value]}</span>)}</div>{perfume.occSource === 'community' && <p className="muted">По сводке отзывов Fragrantica</p>}</div>}</div></div></section>
    <section className="p-section"><div className="p-section__grid"><h2 className="p-section__title"><small>05</small>Кому подойдёт</h2><div className="fit"><div className="fit__card"><h4>Кому</h4><p>{audience}, {character}. {mood && <>Главное настроение — {mood}.</>}</p></div><div className="fit__card"><h4>Когда</h4><p>Лучше всего: {seasonText}, {timeText}. {!!perfume.occ?.length && <>Подходит для поводов: {perfume.occ.map((value) => occasions[value].toLowerCase()).join(', ')}.</>}</p></div><div className="fit__card"><h4>Как наносить</h4><p>{useText}</p></div>{perfume.tip && <div className="fit__tip">{perfume.tip}</div>}</div></div></section>
  </>
}

export function CompareDetails({ perfumes }: { perfumes: Perfume[] }) {
  if (!perfumes.length) return null
  const fields: [string, (perfume: Perfume) => string][] = [
    ['Год', (perfume) => String(perfume.year ?? '—')],
    ['Концентрация', (perfume) => perfume.conc ?? '—'],
    ['Тип аромата', (perfume) => perfume.family],
    ['Описание', (perfume) => perfume.shortDescription || perfume.description],
    ['Аккорды', (perfume) => perfume.accords?.slice(0, 5).map((accord) => accord.name).join(', ') ?? '—'],
    ['Верхние ноты', (perfume) => perfume.notePyramid?.top.join(', ') || '—'],
    ['Ноты сердца', (perfume) => perfume.flatNotes ? '—' : perfume.notePyramid?.mid.join(', ') || '—'],
    ['Без деления на уровни', (perfume) => perfume.flatNotes ? perfume.notes.join(', ') : '—'],
    ['Базовые ноты', (perfume) => perfume.notePyramid?.base.join(', ') || '—'],
    ['Стойкость', (perfume) => longevity[perfume.lon ?? 0]],
    ['Шлейф', (perfume) => sillage[perfume.sil ?? 0]],
    ['Сезон', (perfume) => perfume.seasons?.map((value) => seasons[value]).join(', ') ?? '—'],
    ['Время суток', (perfume) => perfume.times?.map((value) => times[value]).join(', ') ?? '—'],
    ['Повод', (perfume) => perfume.occ?.map((value) => occasions[value]).join(', ') || '—'],
    ['Объёмы', (perfume) => perfume.vols?.map((value) => `${value} мл`).join(', ') ?? '—'],
  ]
  return <div className="compare-details"><table><tbody>{fields.filter(([label]) => label !== 'Без деления на уровни' || perfumes.some((item) => item.flatNotes)).map(([label, getValue]) => <tr key={label}><th>{label}</th>{perfumes.map((perfume) => <td key={perfume.id}>{getValue(perfume)}</td>)}</tr>)}</tbody></table></div>
}
