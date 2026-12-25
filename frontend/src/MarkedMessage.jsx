import { cutMessage } from './marks.js'

export default function MarkedMessage({ message, findings, words, active, onPick }) {
  return (
    <p className="message" dir="auto">
      {cutMessage(message, findings, words).map((part, i) => {
        const text = part.word ? <u>{part.text}</u> : part.text
        if (part.inside.length === 0) return <span key={i}>{text}</span>
        const look = [part.first && 'first', part.last && 'last', part.inside.includes(active) && 'on']
        return (
          <mark key={i} className={look.filter(Boolean).join(' ')} onClick={() => onPick(part.inside[0])}>
            {text}
            {part.ends.map((no) => <sup key={no}>{no}</sup>)}
          </mark>
        )
      })}
    </p>
  )
}
