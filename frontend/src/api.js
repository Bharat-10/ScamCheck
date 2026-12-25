// online the page and the backend share one address
const BASE = import.meta.env.DEV ? 'http://localhost:8080' : ''

export async function checkMessage(message, language) {
  const res = await fetch(`${BASE}/api/check`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ message, language }),
    signal: AbortSignal.timeout(60000), // a free server can take a while to wake up
  })
  if (res.status === 429) throw new Error('busy')
  if (!res.ok) throw new Error(`status ${res.status}`)
  return res.json()
}
