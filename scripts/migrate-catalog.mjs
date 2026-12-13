import { readFile, writeFile } from 'node:fs/promises'
import { join } from 'node:path'
import vm from 'node:vm'

const root = decodeURIComponent(new URL('..', import.meta.url).pathname)
const legacyDir = join(root, 'js')
const output = join(root, 'scripts/catalog-source.json')
const files = ['data.js', ...Array.from({ length: 9 }, (_, index) => `data${index + 2}.js`)]

const context = {}
const firstFile = await readFile(join(legacyDir, files[0]), 'utf8')
vm.runInNewContext(firstFile.replace('const PERFUMES = [];', 'var PERFUMES = [];'), context, { filename: files[0] })

for (const file of files.slice(1)) {
  vm.runInNewContext(await readFile(join(legacyDir, file), 'utf8'), context, { filename: file })
}

const gender = { m: 'Мужской', f: 'Женский', u: 'Унисекс' }
const records = context.PERFUMES.map((perfume) => ({
  id: perfume.id,
  name: perfume.name,
  brand: perfume.brand,
  year: perfume.year,
  gender: gender[perfume.gender] ?? 'Унисекс',
  family: perfume.family,
  description: perfume.desc || perfume.short,
  notes: [...perfume.notes.top, ...perfume.notes.mid, ...perfume.notes.base],
  imageUrl: `https://fimgs.net/mdimg/perfume/375x500.${perfume.img}.jpg`,
  stock: 10,
  available: true,
}))

await writeFile(output, `${JSON.stringify(records, null, 2)}\n`, 'utf8')
console.log(`Migrated ${records.length} perfumes to ${output}`)
