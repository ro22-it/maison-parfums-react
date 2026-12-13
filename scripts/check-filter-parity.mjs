import { readFile } from 'node:fs/promises'
import { join } from 'node:path'
import vm from 'node:vm'
import { FILTER_GROUPS, matchesLegacy } from '../frontend/src/legacyFilters.ts'

const root = decodeURIComponent(new URL('..', import.meta.url).pathname)
const sourceContext = vm.createContext({})
for (const file of ['data.js', ...Array.from({ length: 9 }, (_, index) => `data${index + 2}.js`)]) {
  vm.runInContext(await readFile(join(root, 'js', file), 'utf8'), sourceContext)
}
const oldPerfumes = vm.runInContext('PERFUMES', sourceContext)
const oldApp = await readFile(join(root, 'js/app.js'), 'utf8')
vm.runInContext(oldApp.slice(oldApp.indexOf('const inRange ='), oldApp.indexOf('function updateLiveCount()')), sourceContext)
const oldMatches = vm.runInContext('matches', sourceContext)

const modern = oldPerfumes.map((perfume) => ({
  ...perfume,
  notes: [...perfume.notes.top, ...perfume.notes.mid, ...perfume.notes.base],
  vols: perfume.vols,
}))

const selections = FILTER_GROUPS.flatMap((group) => group.options.map(([value]) => ({ [group.key]: [value] })))
selections.push(
  { family: [oldPerfumes[0].family] },
  { brands: [oldPerfumes[0].brand] },
  { notes: ['Ваниль'] },
  { exclude: ['Ваниль'] },
  { seasons: ['w', 'a'], times: ['n'], notes: ['Ваниль'], exclude: ['Роза'] },
)
const empty = () => ({ q: '', gender: 'all', times: [], seasons: [], occ: [], family: [], lon: [], sil: [], vol: [], conc: [], brands: [], notes: [], exclude: [] })
const differences = []
for (const selection of selections) {
  const oldState = { ...empty(), ...selection }
  const expected = oldPerfumes.filter((perfume) => oldMatches(perfume, oldState)).map((perfume) => perfume.id)
  const actual = modern.filter((perfume) => matchesLegacy(perfume, selection)).map((perfume) => perfume.id)
  if (expected.join('|') !== actual.join('|')) differences.push({ selection, expected: expected.length, actual: actual.length })
}
console.log(`Checked ${selections.length} filter selections on ${oldPerfumes.length} original perfumes: ${differences.length} differences`)
if (differences.length) { console.error(differences.slice(0, 5)); process.exitCode = 1 }

if (process.argv.includes('--live')) {
  const apiUrl = (process.env.MAISON_API_URL || 'http://127.0.0.1:8080').replace(/\/$/, '')
  const getJson = async (path) => {
    const response = await fetch(`${apiUrl}${path}`)
    if (!response.ok) throw new Error(`${path}: HTTP ${response.status}`)
    return response.json()
  }
  const getPage = (page) => getJson(`/api/v1/perfumes?page=${page}&size=100&sort=createdAt&direction=desc`)
  const [firstPage, profileItems] = await Promise.all([
    getPage(0),
    getJson('/api/v1/perfume-profiles'),
  ])
  const otherPages = await Promise.all(Array.from({ length: firstPage.totalPages - 1 }, (_, index) =>
    getPage(index + 1)))
  const products = new Map([firstPage, ...otherPages].flatMap((page) => page.content)
    .map((perfume) => [perfume.externalKey, perfume]))
  const profiles = new Map(profileItems.map((item) => [item.externalKey, item.profile]))
  if (products.size !== firstPage.totalElements) {
    throw new Error(`Уникальных ароматов в выдаче: ${products.size} из ${firstPage.totalElements}`)
  }
  const missing = oldPerfumes.filter((perfume) => !products.has(perfume.id) || !profiles.has(perfume.id))
  if (missing.length) throw new Error(`В API отсутствуют ${missing.length} исходных ароматов или профилей: ${missing.slice(0, 5).map((item) => item.id).join(', ')}`)

  const live = oldPerfumes.map((original) => {
    const product = products.get(original.id)
    const profile = profiles.get(original.id)
    return {
      id: original.id,
      brand: product.brand,
      family: product.family,
      notes: [...profile.notes.top, ...profile.notes.mid, ...profile.notes.base],
      times: profile.times,
      seasons: profile.seasons,
      occ: profile.occ,
      lon: profile.lon,
      sil: profile.sil,
      vols: profile.vols,
      conc: profile.conc,
    }
  })
  const liveDifferences = selections.flatMap((selection) => {
    const oldState = { ...empty(), ...selection }
    const expected = oldPerfumes.filter((perfume) => oldMatches(perfume, oldState)).map((perfume) => perfume.id).sort()
    const actual = live.filter((perfume) => matchesLegacy(perfume, selection)).map((perfume) => perfume.id).sort()
    return expected.join('|') === actual.join('|') ? [] : [{ selection, expected: expected.length, actual: actual.length }]
  })
  console.log(`Checked live API: ${products.size} perfumes, ${profiles.size} profiles, ${selections.length} selections, ${liveDifferences.length} differences`)
  if (liveDifferences.length) { console.error(liveDifferences.slice(0, 5)); process.exitCode = 1 }
  const all = [...products.values()].map((item) => {
    const profile = profiles.get(item.externalKey)
    return { ...item, ...profile, id: item.id, family: item.family, brand: item.brand,
      notes: profile ? Object.values(profile.notes).flat() : [] }
  })
  for (const selection of selections) {
    const params = new URLSearchParams()
    for (const [field, values] of Object.entries(selection)) {
      for (const value of values) params.append(field, value)
    }
    const expected = new Set(all.filter((item) => matchesLegacy(item, selection)).map((item) => item.id))
    const result = await getJson(`/api/v1/perfumes/catalog?${params}`)
    if (expected.size !== result.totalElements || result.items.some((item) => !expected.has(item.perfume.id))) {
      throw new Error(`Фильтр ${JSON.stringify(selection)}: ожидалось ${expected.size}, API вернул ${result.totalElements}`)
    }
  }
  console.log(`Server pagination: ${selections.length} filter counts and first pages match`)
}
