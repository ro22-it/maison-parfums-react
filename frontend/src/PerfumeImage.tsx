const fallback = `${import.meta.env.BASE_URL}fallback-bottle.svg`

export default function PerfumeImage({ src, alt, lazy = false }: { src?: string; alt: string; lazy?: boolean }) {
  const image = src && !src.includes('example.test') ? src : fallback
  return <img decoding="async" src={image} alt={alt} loading={lazy ? 'lazy' : undefined} referrerPolicy="no-referrer" onError={(event) => { if (!event.currentTarget.src.endsWith('/fallback-bottle.svg')) event.currentTarget.src = fallback }} />
}
