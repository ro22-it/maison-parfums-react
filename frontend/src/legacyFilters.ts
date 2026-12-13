import type { Perfume } from './types/perfume'

export const FILTER_GROUPS = [
  { key: 'times', label: 'Время суток', options: [['d', 'День'], ['n', 'Вечер']] },
  { key: 'seasons', label: 'Сезон', options: [['w', 'Зима'], ['s', 'Весна'], ['u', 'Лето'], ['a', 'Осень']] },
  { key: 'occ', label: 'Повод', options: [['e', 'На каждый день'], ['w', 'Работа'], ['s', 'Учёба'], ['d', 'Свидание'], ['p', 'Вечеринка'], ['o', 'Особый случай'], ['g', 'Подарок']] },
  { key: 'lon', label: 'Стойкость', options: [['1-2', 'Слабая'], ['3', 'Средняя'], ['4', 'Стойкая'], ['5', 'Очень стойкая']] },
  { key: 'sil', label: 'Шлейф', options: [['1-2', 'Близкий'], ['3', 'Умеренный'], ['4', 'Сильный'], ['5', 'Огромный']] },
  { key: 'vol', label: 'Объём', options: [['s', 'До 10 мл'], ['m', '30–50 мл'], ['l', 'Больше 50 мл']] },
  { key: 'conc', label: 'Концентрация', options: [['EDC', 'Одеколон'], ['EDT', 'Туалетная вода'], ['EDP', 'Парфюмерная вода'], ['P', 'Духи / Extrait']] },
] as const

export type FilterKey = typeof FILTER_GROUPS[number]['key'] | 'family' | 'brands' | 'notes' | 'exclude'
export type FilterSelection = Partial<Record<FilterKey, string[]>>

function ratingMatches(value: number | undefined, choices: string[]) {
  return value !== undefined && choices.some((choice) => choice.includes('-')
    ? value >= Number(choice.split('-')[0]) && value <= Number(choice.split('-')[1])
    : value === Number(choice))
}

export function matchesLegacy(perfume: Perfume, selected: FilterSelection) {
  const any = (key: 'times' | 'seasons' | 'occ', values?: string[]) => !selected[key]?.length || selected[key]!.some((choice) => values?.includes(choice))
  if (!any('times', perfume.times) || !any('seasons', perfume.seasons) || !any('occ', perfume.occ)) return false
  if (selected.family?.length && !selected.family.includes(perfume.family)) return false
  if (selected.brands?.length && !selected.brands.includes(perfume.brand)) return false
  if (selected.lon?.length && !ratingMatches(perfume.lon, selected.lon)) return false
  if (selected.sil?.length && !ratingMatches(perfume.sil, selected.sil)) return false
  if (selected.vol?.length && !selected.vol.some((choice) => perfume.vols?.some((ml) => choice === 's' ? ml <= 10 : choice === 'm' ? ml >= 30 && ml <= 50 : ml > 50))) return false
  if (selected.conc?.length && !selected.conc.some((choice) => choice === 'P' ? ['Parfum', 'Extrait'].includes(perfume.conc ?? '') : perfume.conc === choice)) return false
  if (!selected.notes?.length && !selected.exclude?.length) return true
  const notes = perfume.notes.map((note) => note.toLowerCase())
  if (selected.notes?.length && !selected.notes.every((choice) => notes.some((note) => note.includes(choice.toLowerCase())))) return false
  if (selected.exclude?.length && selected.exclude.some((choice) => notes.some((note) => note.includes(choice.toLowerCase())))) return false
  return true
}
