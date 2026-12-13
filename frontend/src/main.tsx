import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.tsx'

// Сбрасываем маршрут до первого рендера только при обновлении вкладки.
const navigation = performance.getEntriesByType('navigation')[0] as PerformanceNavigationTiming | undefined
if (navigation?.type === 'reload') {
  const previous = history.scrollRestoration
  history.scrollRestoration = 'manual'
  history.replaceState(history.state, '', location.pathname + location.search)
  const showIntro = () => requestAnimationFrame(() => {
    window.scrollTo({ top: 0, left: 0, behavior: 'instant' })
    history.scrollRestoration = previous
  })
  if (document.readyState === 'complete') showIntro()
  else window.addEventListener('pageshow', showIntro, { once: true })
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
