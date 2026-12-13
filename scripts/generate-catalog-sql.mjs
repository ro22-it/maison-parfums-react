import { readFile, writeFile } from 'node:fs/promises'
import { join } from 'node:path'
import vm from 'node:vm'

const root = decodeURIComponent(new URL('..', import.meta.url).pathname)
const legacyDir = join(root, 'js')
const output = join(root, 'database/catalog_seed.sql')
const files = ['data.js', ...Array.from({ length: 9 }, (_, index) => `data${index + 2}.js`)]
const context = {}

const first = await readFile(join(legacyDir, files[0]), 'utf8')
vm.runInNewContext(first.replace('const PERFUMES = [];', 'var PERFUMES = [];'), context, { filename: files[0] })
for (const file of files.slice(1)) vm.runInNewContext(await readFile(join(legacyDir, file), 'utf8'), context, { filename: file })

const quote = (value) => value === null || value === undefined ? 'NULL' : `'${String(value).replaceAll("'", "''")}'`
const number = (value) => Number.isFinite(value) ? String(value) : 'NULL'
const gender = { m: 'MALE', f: 'FEMALE', u: 'UNISEX' }
const perfumes = context.PERFUMES
const brands = [...new Map(perfumes.map((p) => [p.brand, p.brand])).values()]
const notes = [...new Set(perfumes.flatMap((p) => [...p.notes.top, ...p.notes.mid, ...p.notes.base]))]
const lines = [
  '-- Generated from js/data.js ... js/data10.js. Do not edit manually.',
  '-- Apply after database/schema.sql. All source catalogue values are public/demo data.',
  '',
  'INSERT INTO brands (name) VALUES',
  brands.map((brand, index) => `  (${quote(brand)})${index === brands.length - 1 ? '' : ','}`).join('\n'),
  'ON CONFLICT (name) DO NOTHING;',
  '',
  'INSERT INTO notes (name) VALUES',
  notes.map((note, index) => `  (${quote(note)})${index === notes.length - 1 ? '' : ','}`).join('\n'),
  'ON CONFLICT (name) DO NOTHING;',
  '',
  '-- Full perfume catalogue',
]

for (const perfume of perfumes) {
  lines.push(`INSERT INTO perfumes (external_key, name, brand_id, release_year, gender, family, description, image_url) SELECT ${quote(perfume.id)}, ${quote(perfume.name)}, id, ${number(perfume.year)}, ${quote(gender[perfume.gender] ?? 'UNISEX')}, ${quote(perfume.family)}, ${quote(perfume.desc || perfume.short)}, ${quote(`https://fimgs.net/mdimg/perfume/375x500.${perfume.img}.jpg`)} FROM brands WHERE name = ${quote(perfume.brand)} ON CONFLICT (external_key) DO NOTHING;`)
}

lines.push('', '-- Note links with note stages')
for (const perfume of perfumes) {
  for (const [stage, values] of [['TOP', perfume.notes.top], ['HEART', perfume.notes.mid], ['BASE', perfume.notes.base]]) {
    for (const note of values) {
      lines.push(`INSERT INTO perfume_notes (perfume_id, note_id, note_stage) SELECT p.id, n.id, ${quote(stage)} FROM perfumes p JOIN notes n ON n.name = ${quote(note)} WHERE p.external_key = ${quote(perfume.id)} ON CONFLICT DO NOTHING;`)
    }
  }
}

await writeFile(output, `${lines.join('\n')}\n`, 'utf8')
console.log(`Generated ${perfumes.length} perfumes, ${brands.length} brands and ${notes.length} notes`)
