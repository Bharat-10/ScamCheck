// A sample message, with its risky parts in colour.
export default function Example({ example, language, disabled, onPick }) {
  const { message, risky } = example
  const parts = risky.length ? message.split(new RegExp(`(${risky.map(escape).join('|')})`)) : [message]

  return (
    <button className="example" disabled={disabled} onClick={() => onPick(message)}>
      <strong>{example[language]}</strong>
      <span lang="en">{parts.map((p, i) => (risky.includes(p) ? <em key={i}>{p}</em> : p))}</span>
    </button>
  )
}

function escape(s) {
  return s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}
