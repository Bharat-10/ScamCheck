import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import '@fontsource-variable/geist'
import '@fontsource-variable/noto-sans-devanagari'
import App from './App.jsx'
import './style.css'

createRoot(document.getElementById('root')).render(<StrictMode><App /></StrictMode>)
