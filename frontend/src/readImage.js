// Reads the text in a screenshot. This runs in the browser, so the picture never leaves the device.
export async function readImage(file, onProgress) {
  const { createWorker } = await import('tesseract.js')
  const worker = await createWorker(['eng', 'hin'], 1, {
    logger: (m) => m.status === 'recognizing text' && onProgress(Math.round(m.progress * 100)),
  })
  try {
    const { data } = await worker.recognize(file)
    // a chat bubble wraps its lines, so single line breaks are not real ones
    return data.text.trim()
      .replace(/[ \t]*\n(?!\s*\n)[ \t]*/g, ' ')
      .replace(/\s*\n\s*/g, '\n')
      .replace(/(https?:\/\/\S*-) (?=\S)/g, '$1') // a link that wrapped at a dash
      .slice(0, 2000)
  } finally {
    await worker.terminate()
  }
}
