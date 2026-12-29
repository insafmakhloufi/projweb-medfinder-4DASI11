import '@fontsource-variable/bricolage-grotesque'
import '@fontsource-variable/figtree'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import App from './App'
import { startAuth } from './auth'
import './styles.css'

const authReady = await startAuth()

createRoot(document.getElementById('root')).render(
  <BrowserRouter>
    <App authReady={authReady} />
  </BrowserRouter>,
)
