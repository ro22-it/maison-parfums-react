import { readFile, writeFile } from 'node:fs/promises'
import { join } from 'node:path'
import vm from 'node:vm'

const root = decodeURIComponent(new URL('..', import.meta.url).pathname)
const context = vm.createContext({})
const files = ['data.js', ...Array.from({ length: 9 }, (_, index) => `data${index + 2}.js`)]
for (const file of files) {
  vm.runInContext(await readFile(join(root, 'js', file), 'utf8'), context, { filename: file })
}
const perfumes = vm.runInContext('PERFUMES', context)
const quote = (value) => `'${String(value).replaceAll("'", "''")}'`
const rows = perfumes.map((perfume) => {
  const { id, ...profile } = perfume
  return `  (${quote(id)}, ${quote(JSON.stringify(profile))}::jsonb)`
})
const sql = [
  '-- Полный профиль каждого аромата из исходного сайта.',
  'CREATE TABLE perfume_profiles (',
  '  perfume_id BIGINT PRIMARY KEY REFERENCES perfumes(id) ON DELETE CASCADE,',
  '  profile JSONB NOT NULL',
  ');',
  'INSERT INTO perfume_profiles (perfume_id, profile)',
  'SELECT p.id, source.profile FROM (VALUES',
  rows.join(',\n'),
  ') AS source(external_key, profile)',
  'JOIN perfumes p ON p.external_key = source.external_key',
  'ON CONFLICT (perfume_id) DO UPDATE SET profile = EXCLUDED.profile;',
]
const output = join(root, 'backend/src/main/resources/db/migration/V5__perfume_profiles.sql')
await writeFile(output, `${sql.join('\n')}\n`, 'utf8')
console.log(`Generated ${perfumes.length} full perfume profiles`)

const orderRows = perfumes.map((perfume, index) => `  (${quote(perfume.id)}, ${index})`)
const orderSql = [
  '-- Порядок исходного каталога для сортировки «По популярности».',
  'UPDATE perfume_profiles pp',
  "SET profile = jsonb_set(pp.profile, '{catalogOrder}', to_jsonb(source.catalog_order))",
  'FROM perfumes p, (VALUES',
  orderRows.join(',\n'),
  ') AS source(external_key, catalog_order)',
  'WHERE pp.perfume_id = p.id AND p.external_key = source.external_key;',
]
await writeFile(join(root, 'backend/src/main/resources/db/migration/V6__catalog_order.sql'), `${orderSql.join('\n')}\n`, 'utf8')
