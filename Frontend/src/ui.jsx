import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react'
import { X } from 'lucide-react'

export const price = (value) => `${Number(value).toFixed(3).replace('.', ',')} DT`
export const date = (value) =>
  new Date(value).toLocaleString('fr-FR', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' })

/** Charge des données ; reload() les relit, refreshMs les relit régulièrement. */
export function useLoad(load, deps = [], refreshMs) {
  const [state, setState] = useState({ data: null, error: null })
  const latest = useRef(0)
  const reload = useCallback(async () => {
    const call = ++latest.current
    try {
      const data = await load()
      if (call === latest.current) setState({ data, error: null })
    } catch (error) {
      if (call === latest.current) setState((old) => ({ data: old.data, error: error.message }))
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps)
  useEffect(() => {
    setState({ data: null, error: null })
    reload()
    const timer = refreshMs && setInterval(reload, refreshMs)
    return () => {
      latest.current++
      clearInterval(timer)
    }
  }, [reload, refreshMs])
  return { ...state, reload }
}

const ToastContext = createContext()
export const useToast = () => useContext(ToastContext)

export function ToastProvider({ children }) {
  const [toast, setToast] = useState(null)
  const box = useRef()
  useEffect(() => {
    if (!toast) return
    // popover : le message passe devant une fenêtre ouverte
    box.current.showPopover?.()
    const timer = setTimeout(() => setToast(null), 5000)
    return () => clearTimeout(timer)
  }, [toast])
  /** Lance une action, affiche le succès ou l'erreur ; renvoie true si elle a réussi. */
  const run = useCallback(async (action, success) => {
    try {
      await action()
      if (success) setToast({ id: Date.now(), text: success })
      return true
    } catch (error) {
      setToast({ id: Date.now(), text: error.message, error: true })
      return false
    }
  }, [])
  return (
    <ToastContext.Provider value={run}>
      {children}
      <div role="status" aria-live="polite">
        {toast && <p key={toast.id} ref={box} popover="manual" className={`toast ${toast.error ? 'toast-error' : ''}`}>{toast.text}</p>}
      </div>
    </ToastContext.Provider>
  )
}

export function Page({ title, intro, action, children }) {
  return (
    <main className="page">
      <header className="page-head">
        <div>
          <h1>{title}</h1>
          {intro && <p className="muted">{intro}</p>}
        </div>
        {action}
      </header>
      {children}
    </main>
  )
}

/** Affiche le chargement, l'erreur, l'état vide, ou le contenu. */
export function Loaded({ state, empty, children }) {
  if (state.error && !state.data) {
    return (
      <div className="notice notice-error">
        <p>{state.error}</p>
        <button className="btn btn-quiet" onClick={state.reload}>Réessayer</button>
      </div>
    )
  }
  if (!state.data) return <p className="muted loading">Chargement…</p>
  if (Array.isArray(state.data) && state.data.length === 0) return <p className="notice">{empty}</p>
  return children(state.data)
}

export function Dialog({ title, onClose, children }) {
  const ref = useRef()
  useEffect(() => { ref.current.showModal() }, [])
  return (
    <dialog ref={ref} onClose={onClose}>
      <header>
        <h2>{title}</h2>
        <button className="icon-btn" aria-label="Fermer" onClick={() => ref.current.close()}><X size={20} /></button>
      </header>
      {children}
    </dialog>
  )
}

/** fields : [{ name, label, type, options, ...attributs }]. onSubmit reçoit les valeurs converties. */
export function Form({ fields, initial = {}, submit, onSubmit }) {
  const [busy, setBusy] = useState(false)
  async function send(event) {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    const values = Object.fromEntries(fields.map(({ name, type }) => {
      if (type === 'checkbox') return [name, data.has(name)]
      if (type === 'number') return [name, Number(data.get(name))]
      return [name, data.get(name).trim()]
    }))
    setBusy(true)
    await onSubmit(values)
    setBusy(false)
  }
  return (
    <form className="form" onSubmit={send}>
      {fields.map(({ name, label, type = 'text', options, ...rest }) =>
        type === 'checkbox' ? (
          <label key={name} className="check">
            <input type="checkbox" name={name} defaultChecked={initial[name]} /> {label}
          </label>
        ) : (
          <label key={name}>
            {label}
            {options ? (
              <select name={name} defaultValue={initial[name]} required>
                {options.map(([value, text]) => <option key={value} value={value}>{text}</option>)}
              </select>
            ) : type === 'textarea' ? (
              <textarea name={name} defaultValue={initial[name]} rows={4} required {...rest} />
            ) : (
              <input type={type} name={name} defaultValue={initial[name]} required {...rest} />
            )}
          </label>
        ),
      )}
      <button className="btn" disabled={busy}>{busy ? 'Envoi…' : submit}</button>
    </form>
  )
}

const STATUS = {
  PENDING: ['En attente', 'wait'], ACCEPTED: ['Acceptée', 'ok'], REFUSED: ['Refusée', 'bad'],
  READY: ['Prête à retirer', 'ready'], PICKED_UP: ['Retirée', 'done'], CANCELLED: ['Annulée', 'done'],
  ACTIVE: ['Active', 'wait'], TRIGGERED: ['De retour en stock', 'ready'],
}
export function Status({ value }) {
  const [text, tone] = STATUS[value] ?? [value, 'done']
  return <span className={`tag tag-${tone}`}>{text}</span>
}

export function StockTag({ stock }) {
  if (!stock.available) return <span className="tag tag-bad">Rupture</span>
  if (stock.lowStock) return <span className="tag tag-wait">Stock faible : {stock.quantity}</span>
  return <span className="tag tag-ok">En stock : {stock.quantity}</span>
}
