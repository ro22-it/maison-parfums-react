import { readFile, writeFile } from 'node:fs/promises'
import { join } from 'node:path'

const root = decodeURIComponent(new URL('..', import.meta.url).pathname)
const source = await readFile(join(root, 'js/notes.js'), 'utf8')
const lines = source.match(/const NOTE_INFO = Object\.fromEntries\(`([\s\S]*?)`\.split\('\\n'\)/)?.[1]
if (!lines) throw new Error('Справочник нот не найден')
const entries = lines.split('\n').map((line) => {
  const [name, family, description] = line.split('|')
  return [name.toLowerCase().replaceAll('ё', 'е'), [family, description]]
})
const output = `// Сгенерировано из справочника исходного сайта.\nexport const noteInfo: Record<string, [string, string]> = ${JSON.stringify(Object.fromEntries(entries), null, 2)}\n\nexport function describeNote(name: string) {\n  const key = name.toLowerCase().replaceAll('ё', 'е').trim()\n  if (noteInfo[key]) return noteInfo[key]\n  const words = \` \${key.replace(/[^a-zа-я0-9 -]/g, ' ')} \`\n  const match = Object.keys(noteInfo).filter((candidate) => words.includes(\` \${candidate} \`)).sort((left, right) => right.length - left.length)[0]\n  return match ? noteInfo[match] : undefined\n}\n`
await writeFile(join(root, 'frontend/src/data/noteInfo.ts'), output)
console.log(`Generated ${entries.length} note descriptions`)
