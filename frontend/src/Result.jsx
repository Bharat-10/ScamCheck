import { findingsHindi } from './text.js'
import MarkedMessage from './MarkedMessage.jsx'

const ROUND = 2 * Math.PI * 52

export default function Result({ message, result, findings, language, t, busy, active, onPick }) {
  const { level, score, modelScore, explanation, explainedBy, words: modelWords } = result
  const words = (f) => (language === 'hi' && findingsHindi[f.id]) || [f.title, f.why]

  return (
    <div className={`result ${level.toLowerCase()}`} aria-busy={busy}>
      <section className="verdict" aria-live="polite">
        <div className="ring" role="img" aria-label={`${t.risk}: ${score}/100`}>
          <svg viewBox="0 0 120 120">
            <circle cx="60" cy="60" r="52" />
            <circle className="fill" cx="60" cy="60" r="52" strokeDasharray={`${(ROUND * score) / 100} ${ROUND}`} />
          </svg>
          <div><strong>{score}</strong><span>{t.risk}</span></div>
        </div>
        <div>
          <h1 tabIndex={-1} id="verdict">{t.level[level]}</h1>
          <p>{explanation}</p>
          {explainedBy === 'ai' && <p className="note">{t.ai}</p>}
        </div>
      </section>

      <section className="found">
        <h2>{t.message}</h2>
        <MarkedMessage message={message} findings={findings} words={modelWords} active={active} onPick={onPick} />
        {findings.length > 0 && (
          <>
            <h2>{t.signs}</h2>
            <ol className="signs">
              {findings.map((f) => (
                <li key={f.no} className={active === f.no ? 'on' : ''} onMouseEnter={() => onPick(f.no)} onMouseLeave={() => onPick(null)}>
                  <b>{f.no}</b>
                  <div><strong>{words(f)[0]}</strong><span>{words(f)[1]}</span></div>
                </li>
              ))}
            </ol>
          </>
        )}
        {findings.length === 0 && level !== 'LOW' && <p className="gap">{t.noSigns}</p>}

        <h2>{t.modelTitle}</h2>
        <div className="model">
          <strong>{modelScore}<small>/100</small></strong>
          <div>
            <p>{t.model}</p>
            {modelWords.length > 0 && <p><u>{t.modelWords}</u></p>}
          </div>
        </div>
      </section>

      <aside>
        <section className="card">
          <h2>{t.doTitle}</h2>
          <ul>{t.todo[level].map((line) => <li key={line}>{line}</li>)}</ul>
        </section>
        {level !== 'LOW' && (
          <section className="card help">
            <h2>{t.lost}</h2>
            <a className="button" href="tel:1930">{t.call}</a>
            <p>{t.or} <a href="https://cybercrime.gov.in">cybercrime.gov.in</a></p>
            <p>{t.report} <a href="https://sancharsaathi.gov.in/sfc/">sancharsaathi.gov.in</a></p>
          </section>
        )}
      </aside>
    </div>
  )
}
