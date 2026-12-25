import { useEffect, useMemo, useRef, useState } from 'react'
import { checkMessage } from './api.js'
import { numberFindings } from './marks.js'
import { readImage } from './readImage.js'
import { examples, text } from './text.js'
import Example from './Example.jsx'
import Result from './Result.jsx'

export default function App() {
  const [language, setLanguage] = useState('en')
  const [message, setMessage] = useState('')
  const [result, setResult] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  const [active, setActive] = useState(null)
  const [reading, setReading] = useState(null) // percent while a screenshot is being read
  const [fromImage, setFromImage] = useState(false)
  const box = useRef(null)
  const latest = useRef(0)
  const t = text[language]
  const findings = useMemo(() => (result ? numberFindings(result.findings) : []), [result])

  useEffect(() => { document.documentElement.lang = language }, [language])

  async function check(value, lang = language) {
    if (!value.trim()) {
      setError('empty')
      box.current?.focus()
      return
    }
    const id = ++latest.current
    setMessage(value)
    setError(null)
    setBusy(true)
    try {
      const answer = await checkMessage(value, lang)
      if (id !== latest.current) return
      const first = !result
      setResult(answer)
      if (first) setTimeout(() => {
        window.scrollTo(0, 0)
        document.getElementById('verdict')?.focus()
      })
    } catch (e) {
      if (id === latest.current) setError(e.message === 'busy' ? 'busy' : 'failed')
    } finally {
      if (id === latest.current) setBusy(false)
    }
  }

  async function addImage(file) {
    if (!file?.type.startsWith('image/') || reading !== null) return
    const id = ++latest.current
    setError(null)
    setReading(0)
    try {
      const found = await readImage(file, setReading)
      if (id !== latest.current) return
      if (!found) throw new Error('no text')
      setMessage(found)
      setFromImage(true)
      box.current?.focus()
    } catch {
      if (id === latest.current) setError('image')
    } finally {
      setReading(null)
    }
  }

  function pasteImage(e) {
    const file = [...e.clipboardData.files].find((f) => f.type.startsWith('image/'))
    if (!file) return
    e.preventDefault()
    addImage(file)
  }

  function switchTo(lang) {
    setLanguage(lang)
    if (result && lang !== language) check(message, lang) // the explanation comes in one language
  }

  function reset() {
    latest.current++
    setResult(null)
    setMessage('')
    setFromImage(false)
    setError(null)
    setBusy(false)
    setTimeout(() => box.current?.focus())
  }

  return (
    <>
      <header>
        <button className="logo" onClick={reset}><img src="/icon.svg" alt="" />ScamCheck</button>
        <div className="langs">
          <button lang="en" aria-pressed={language === 'en'} onClick={() => switchTo('en')}>English</button>
          <button lang="hi" aria-pressed={language === 'hi'} onClick={() => switchTo('hi')}>हिन्दी</button>
        </div>
      </header>

      {result ? (
        <main>
          <Result message={message} result={result} findings={findings} language={language} t={t} busy={busy}
            active={active} onPick={setActive} />
          {error && <p className="error" role="alert">{t.errors[error]}</p>}
          <button className="button again" onClick={reset}>{t.again}</button>
        </main>
      ) : (
        <main className="start">
          <h1>{t.title}</h1>
          <p className="intro">{t.intro}</p>
          <form onSubmit={(e) => { e.preventDefault(); check(message) }}
            onDragOver={(e) => e.preventDefault()}
            onDrop={(e) => { e.preventDefault(); addImage(e.dataTransfer.files[0]) }}>
            <textarea aria-label={t.label} ref={box} value={message} maxLength={2000} rows={4} dir="auto"
              placeholder={t.placeholder} onPaste={pasteImage} onChange={(e) => setMessage(e.target.value)} />
            <div className="actions">
              <label className={`button plain ${reading !== null ? 'wait' : ''}`}>
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <rect x="3" y="4" width="18" height="16" rx="3" /><circle cx="9" cy="10" r="1.500" /><path d="m4 18 5.500-5 3.500 3 3-2.500 4 3.500" />
                </svg>
                <span role="status">{reading === null ? t.image : t.reading(reading)}</span>
                <input type="file" accept="image/*" disabled={reading !== null}
                  onChange={(e) => { addImage(e.target.files[0]); e.target.value = '' }} />
              </label>
              <button className="button" disabled={busy || reading !== null}>{busy ? t.checking : t.check}</button>
            </div>
          </form>
          {error && <p className="error" role="alert">{t.errors[error]}</p>}
          {fromImage && message && !error && <p className="hint">{t.readDone}</p>}
          <p className="note">{t.privacy}</p>

          <h2>{t.try}</h2>
          <div className="examples">
            {examples.map((x) => <Example key={x.en} example={x} language={language} disabled={busy || reading !== null} onPick={(m) => check(m)} />)}
          </div>
        </main>
      )}
    </>
  )
}
