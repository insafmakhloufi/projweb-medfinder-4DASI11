import { useEffect, useState } from 'react'
import { BellPlus, MessageCircle, Search as SearchIcon } from 'lucide-react'
import { api } from '../api'
import { login } from '../auth'
import { Dialog, Form, Loaded, StockTag, price, useLoad, useToast } from '../ui'

export const FORMS = {
  COMPRIME: 'Comprimé', GELULE: 'Gélule', SIROP: 'Sirop', SACHET: 'Sachet',
  INHALATEUR: 'Inhalateur', INJECTABLE: 'Injectable', POMMADE: 'Pommade',
}

export function Search({ me }) {
  const [text, setText] = useState('')
  const [query, setQuery] = useState('')
  const [category, setCategory] = useState('')
  const [selected, setSelected] = useState(null)

  // attend la fin de la frappe avant d'interroger medicine-service
  useEffect(() => {
    const timer = setTimeout(() => setQuery(text.trim()), 300)
    return () => clearTimeout(timer)
  }, [text])

  const categories = useLoad(() => api('/categories'))
  const medicines = useLoad(async () => {
    const params = new URLSearchParams({ q: query, size: 50 })
    if (category) params.set('categoryId', category)
    return (await api(`/medicines?${params}`)).content
  }, [query, category])
  const current = medicines.data?.find((m) => m.id === selected) ?? medicines.data?.[0]

  return (
    <>
      <section className="hero">
        <h1>Quel médicament cherchez-vous ?</h1>
        <label className="searchbox">
          <SearchIcon size={22} aria-hidden="true" />
          <input type="search" value={text} onChange={(e) => setText(e.target.value)}
            placeholder="Nom ou principe actif" aria-label="Nom ou principe actif du médicament" autoFocus />
        </label>
        <div className="chips" role="group" aria-label="Catégorie">
          <button aria-pressed={category === ''} onClick={() => setCategory('')}>Toutes</button>
          {categories.data?.map((c) => (
            <button key={c.id} aria-pressed={category === c.id} onClick={() => setCategory(c.id)}>{c.name}</button>
          ))}
        </div>
      </section>
      <main className="page">
        <Loaded state={medicines} empty="Aucun médicament ne correspond. Essayez le principe actif, par exemple « paracétamol ».">
          {(list) => (
            <div className="split">
              <ul className="results">
                {list.map((m) => (
                  <li key={m.id}>
                    <button aria-current={m.id === current.id} onClick={() => setSelected(m.id)}>
                      <b>{m.name}</b>
                      <span className="muted">{m.activeIngredient} · {FORMS[m.form]}</span>
                    </button>
                  </li>
                ))}
              </ul>
              <Medicine key={current.id} medicine={current} me={me} onSelect={(m) => { setCategory(''); setText(m.name); setSelected(m.id) }} />
            </div>
          )}
        </Loaded>
      </main>
    </>
  )
}

function Medicine({ medicine, me, onSelect }) {
  const run = useToast()
  const [booking, setBooking] = useState(null)
  const [writing, setWriting] = useState(null)
  const generics = useLoad(() => api(`/medicines/${medicine.id}/alternatives`), [medicine.id])
  const pharmacies = useLoad(async () => {
    const [stocks, known] = await Promise.all([
      api(`/stocks?medicineId=${medicine.id}`),
      // le nom des pharmacies demande d'être connecté ; sans lui, on affiche leur numéro
      me ? api('/pharmacies').catch(() => []) : [],
    ])
    return stocks
      .map((stock) => ({ stock, pharmacy: known.find((p) => p.id === stock.pharmacyId) }))
      .filter(({ pharmacy }) => pharmacy?.active !== false)
      .sort((a, b) => b.stock.available - a.stock.available || a.stock.price - b.stock.price)
  }, [medicine.id])
  const isPatient = me?.role === 'PATIENT'
  const name = ({ stock, pharmacy }) => pharmacy?.name ?? `Pharmacie n°${stock.pharmacyId}`

  return (
    <article className="medicine">
      <h2>{medicine.name}</h2>
      <p className="muted">{medicine.activeIngredient}, {medicine.dosage} · {medicine.manufacturer} · {medicine.category.name}</p>
      {medicine.prescriptionRequired && <p><span className="tag tag-wait">Sur ordonnance</span></p>}

      <h3>Disponibilité en pharmacie</h3>
      <Loaded state={pharmacies} empty="Aucune pharmacie ne propose ce médicament pour le moment.">
        {(list) => (
          <ul className="rows">
            {list.map((item) => (
              <li key={item.stock.id}>
                <div>
                  <b>{name(item)}</b>
                  {item.pharmacy && <span className="muted">{item.pharmacy.address}, {item.pharmacy.city} · {item.pharmacy.phone}{item.pharmacy.onDuty && ' · de garde'}</span>}
                </div>
                <StockTag stock={item.stock} />
                <b className="price">{price(item.stock.price)}</b>
                <div className="actions">
                  {isPatient && <button className="icon-btn" aria-label={`Écrire à ${name(item)}`} title="Écrire à la pharmacie" onClick={() => setWriting(item)}><MessageCircle size={20} /></button>}
                  {item.stock.available
                    ? (isPatient || !me) && <button className="btn" onClick={() => (me ? setBooking(item) : login())}>Réserver</button>
                    : (isPatient || !me) && (
                      <button className="btn btn-quiet" onClick={() => (me
                        ? run(() => api('/alerts', { method: 'POST', body: { medicineId: medicine.id, pharmacyId: item.stock.pharmacyId } }), 'Alerte créée. Vous serez prévenu dès le retour en stock.')
                        : login())}><BellPlus size={18} /> M'alerter</button>
                    )}
                </div>
              </li>
            ))}
          </ul>
        )}
      </Loaded>
      {!me && <p className="muted">Connectez-vous pour voir le nom des pharmacies et réserver.</p>}

      {generics.data?.length > 0 && (
        <>
          <h3>Génériques</h3>
          <div className="chips">
            {generics.data.map((g) => <button key={g.id} onClick={() => onSelect(g)}>{g.name} · {price(g.price)}</button>)}
          </div>
        </>
      )}

      {booking && (
        <Dialog title={`Réserver à ${name(booking)}`} onClose={() => setBooking(null)}>
          <p>{medicine.name}, {price(booking.stock.price)} l'unité. Vous payez au retrait.</p>
          <Form submit="Réserver" initial={{ quantity: 1 }}
            fields={[{ name: 'quantity', label: 'Quantité', type: 'number', min: 1, max: booking.stock.quantity }]}
            onSubmit={async ({ quantity }) => {
              const ok = await run(() => api('/reservations', { method: 'POST', body: { pharmacyId: booking.stock.pharmacyId, lines: [{ medicineId: medicine.id, quantity }] } }),
                'Réservation envoyée. Retrouvez votre code dans « Mes réservations ».')
              pharmacies.reload()
              if (ok) setBooking(null)
            }} />
        </Dialog>
      )}
      {writing && (
        <Dialog title={`Écrire à ${name(writing)}`} onClose={() => setWriting(null)}>
          <Form submit="Envoyer" fields={[{ name: 'content', label: 'Votre message', type: 'textarea', maxLength: 1000 }]}
            onSubmit={async (values) => {
              if (await run(() => api('/conversations', { method: 'POST', body: { pharmacyId: writing.stock.pharmacyId, ...values } }), 'Message envoyé.')) setWriting(null)
            }} />
        </Dialog>
      )}
    </article>
  )
}
