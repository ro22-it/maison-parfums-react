import { readFile, writeFile } from 'node:fs/promises'
import { join } from 'node:path'

const root = decodeURIComponent(new URL('..', import.meta.url).pathname)
const perfumes = JSON.parse(await readFile(join(root, 'scripts/catalog-source.json'), 'utf8'))

const quote = (value) => value === null || value === undefined ? 'NULL' : `'${String(value).replaceAll("'", "''")}'`
const number = (value) => Number.isFinite(value) ? String(value) : 'NULL'
const gender = { 'Мужской': 'MALE', 'Женский': 'FEMALE', 'Унисекс': 'UNISEX', MALE: 'MALE', FEMALE: 'FEMALE', UNISEX: 'UNISEX' }
const notes = [...new Set(perfumes.flatMap((perfume) => perfume.notes ?? []))]
// Исторический заголовок оставлен для совпадения контрольной суммы уже применённой миграции.
const lines = [
  '-- Generated from frontend/src/data/perfumes.ts. Do not edit manually.',
  '-- Full educational catalogue for the Maison Parfums backend.',
  '',
  'INSERT INTO notes (name) VALUES',
  notes.map((note, index) => `  (${quote(note)})${index === notes.length - 1 ? '' : ','}`).join('\n'),
  'ON CONFLICT (name) DO NOTHING;',
  '',
  'INSERT INTO perfumes (external_key, name, brand, "year", gender, family, image_url, description) VALUES',
  perfumes.map((perfume, index) => `  (${quote(perfume.id)}, ${quote(perfume.name)}, ${quote(perfume.brand)}, ${number(perfume.year)}, ${quote(gender[perfume.gender] ?? 'UNISEX')}, ${quote(perfume.family)}, ${quote(perfume.imageUrl)}, ${quote(perfume.description)})${index === perfumes.length - 1 ? '' : ','}`).join('\n'),
  'ON CONFLICT (external_key) DO UPDATE SET name = EXCLUDED.name, brand = EXCLUDED.brand, "year" = EXCLUDED."year", gender = EXCLUDED.gender, family = EXCLUDED.family, image_url = EXCLUDED.image_url, description = EXCLUDED.description;',
  '',
  'INSERT INTO perfume_notes (perfume_id, note_id)',
  'SELECT p.id, n.id FROM (VALUES',
]

const links = perfumes.flatMap((perfume) => (perfume.notes ?? []).map((note) => `  (${quote(perfume.id)}, ${quote(note)})`))
lines.push(links.join(',\n'))
lines.push(') AS v(external_key, note_name) JOIN perfumes p ON p.external_key = v.external_key JOIN notes n ON n.name = v.note_name')
lines.push('ON CONFLICT (perfume_id, note_id) DO NOTHING;')

const output = join(root, 'backend/src/main/resources/db/migration/V3__catalog_seed.sql')
await writeFile(output, `${lines.join('\n')}\n`, 'utf8')
console.log(`Generated ${perfumes.length} perfumes, ${notes.length} notes and ${links.length} note links`)
