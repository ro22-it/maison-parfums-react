import { useState } from 'react'

interface Props {
  label: string
  hint: string
  placeholder: string
  options: string[]
  selected: string[]
  onAdd: (value: string) => void
  onRemove: (value: string) => void
  maxSuggestions?: number
  exclude?: boolean
}

export default function TagFilterInput({ label, hint, placeholder, options, selected, onAdd, onRemove, maxSuggestions = 12, exclude = false }: Props) {
  const [query, setQuery] = useState('')
  const [open, setOpen] = useState(false)
  const matches = options.filter((option) => !selected.includes(option) && option.toLocaleLowerCase('ru').includes(query.trim().toLocaleLowerCase('ru'))).slice(0, maxSuggestions)

  const choose = (value: string) => {
    onAdd(value)
    setQuery('')
    setOpen(false)
  }

  return <div className="filter">
    <div className="filter__label">{label}<small>{hint}</small></div>
    <div className="tag-input" onBlur={(event) => { if (!event.currentTarget.contains(event.relatedTarget)) setOpen(false) }}>
      <input type="text" value={query} onChange={(event) => { setQuery(event.target.value); setOpen(true) }} onFocus={() => setOpen(true)} onClick={() => setOpen(true)} onKeyDown={(event) => {
        if (event.key === 'Escape') setOpen(false)
        if (event.key === 'Enter' && matches.length) { event.preventDefault(); choose(matches[0]) }
      }} placeholder={placeholder} autoComplete="off" aria-label={label} aria-expanded={open && matches.length > 0} />
      <div className={open && matches.length ? 'suggest open' : 'suggest'}>{matches.map((option) => <button type="button" key={option} onMouseDown={(event) => event.preventDefault()} onClick={() => choose(option)}>{option}</button>)}</div>
      {!!selected.length && <div className="tag-input__tags">{selected.map((value) => <span className={exclude ? 'tag minus' : 'tag'} key={value}>{exclude ? '− ' : ''}{value}<button type="button" aria-label={`Убрать ${value}`} onClick={() => onRemove(value)}>×</button></span>)}</div>}
    </div>
  </div>
}
