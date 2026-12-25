// Orders findings by where they sit in the message and gives each one a number.
export function numberFindings(findings) {
  return [...findings]
    .sort((a, b) => a.start - b.start || b.end - a.end)
    .map((f, i) => ({ ...f, no: i + 1 }))
}

// Cuts the message wherever a finding or a model word starts or ends, so overlaps all get marked.
export function cutMessage(message, findings, words) {
  const marked = (at) => findings.some((f) => f.start <= at && f.end > at)
  const edges = [...findings, ...words].flatMap((x) => [x.start, x.end])
  const cuts = [...new Set([0, message.length, ...edges])].sort((a, b) => a - b)
  return cuts.slice(0, -1).map((from, i) => {
    const to = cuts[i + 1]
    return {
      text: message.slice(from, to),
      inside: findings.filter((f) => f.start <= from && f.end >= to).map((f) => f.no),
      ends: findings.filter((f) => f.end === to).map((f) => f.no),
      first: !marked(from - 1),
      last: !marked(to),
      word: words.some((w) => w.start <= from && w.end >= to),
    }
  })
}
