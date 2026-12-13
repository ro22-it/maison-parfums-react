import type { Perfume } from './types/perfume'

export function similarTo(source: Perfume, perfumes: Perfume[], count = 12) {
  return perfumes.filter((candidate) => candidate.id !== source.id).map((candidate) => {
    const candidateAccords = new Map(candidate.accords?.map((accord) => [accord.name, accord.value]))
    let score = source.accords?.reduce((sum, accord) => sum + (candidateAccords.has(accord.name) ? Math.min(accord.value, candidateAccords.get(accord.name)!) / 25 : 0), 0) ?? 0
    const sourceNotes = new Set(source.notes.map((note) => note.toLowerCase()))
    score += candidate.notes.filter((note) => sourceNotes.has(note.toLowerCase())).length * 1.2
    if (source.family === candidate.family) score += 3
    if (source.gender === candidate.gender || source.gender === 'Унисекс' || candidate.gender === 'Унисекс') score += 1
    score += (source.seasons?.filter((season) => candidate.seasons?.includes(season)).length ?? 0) * 0.4
    return { candidate, score }
  }).filter((item) => item.score > 0).sort((left, right) => right.score - left.score).slice(0, count).map((item) => item.candidate)
}
