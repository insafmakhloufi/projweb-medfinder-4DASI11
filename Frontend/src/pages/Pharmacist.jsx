import { useState } from 'react'
import { api } from '../api'
import { Dialog, Form, Loaded, Page, Status, StockTag, date, price, useLoad, useToast } from '../ui'
import { Lines } from './Patient'

/** Pharmacies du pharmacien connecté, et celle qu'il a choisie. */
function useMyPharmacy(me) {
  const [selected, setSelected] = useState(null)
  const state = useLoad(async () =>
    (await api('/pharmacies')).filter((p) => p.pharmacistUsername.toLowerCase() === me.name.toLowerCase()), [me.name])
  const pharmacy = state.data?.find((p) => p.id === selected) ?? state.data?.[0]
  const picker = state.data?.length > 1 && (
    <select aria-label="Pharmacie" value={pharmacy.id} onChange={(e) => setSelected(Number(e.target.value))}>
      {state.data.map((p) => <option key={p.id} value={p.id}>{p.name}</option>)}
    </select>
  )
  return { state, pharmacy, picker }
}
const NO_PHARMACY = 'Aucune pharmacie à votre nom. Créez-la dans « Ma pharmacie ».'

const NEXT = {
  PENDING: [['ACCEPTED', 'Accepter'], ['REFUSED', 'Refuser']],
  ACCEPTED: [['READY', 'Marquer comme prête']],
  READY: [['PICKED_UP', 'Remettre au patient']],
}

export function ReceivedReservations({ me }) {
  const { state, pharmacy, picker } = useMyPharmacy(me)
  return (
    <Page title="Réservations reçues" intro={pharmacy?.name} action={picker}>
      <Loaded state={state} empty={NO_PHARMACY}>{() => <Reservations key={pharmacy.id} pharmacyId={pharmacy.id} />}</Loaded>
    </Page>
  )
}

function Reservations({ pharmacyId }) {
  const run = useToast()
  const [pickup, setPickup] = useState(null)
  const reservations = useLoad(() => api(`/reservations?pharmacyId=${pharmacyId}`), [pharmacyId], 10_000)
  const change = async (id, status, pickupCode) => {
    const ok = await run(() => api(`/reservations/${id}/status`, { method: 'PATCH', body: { status, pickupCode } }), 'Le patient est prévenu.')
    reservations.reload()
    return ok
  }
  return (
    <>
      <Loaded state={reservations} empty="Aucune réservation reçue pour le moment.">
        {(list) => (
          <ul className="cards">
            {list.map((r) => (
              <li key={r.id} className="card">
                <header><b>{r.patientUsername}</b><Status value={r.status} /></header>
                <Lines lines={r.lines} />
                <p className="total">Total <b>{price(r.totalAmount)}</b></p>
                <footer>
                  <small className="muted">N°{r.id}, {date(r.createdAt)}</small>
                  <div className="actions">
                    {NEXT[r.status]?.map(([status, label]) => (
                      <button key={status} className={`btn ${status === 'REFUSED' ? 'btn-quiet' : ''}`}
                        onClick={() => (status === 'PICKED_UP' ? setPickup(r) : change(r.id, status))}>{label}</button>
                    ))}
                  </div>
                </footer>
              </li>
            ))}
          </ul>
        )}
      </Loaded>
      {pickup && (
        <Dialog title={`Remettre la réservation n°${pickup.id}`} onClose={() => setPickup(null)}>
          <p>Demandez à {pickup.patientUsername} son code de retrait.</p>
          <Form submit="Valider le retrait" fields={[{ name: 'code', label: 'Code de retrait', placeholder: 'MF-…', autoComplete: 'off' }]}
            onSubmit={async ({ code }) => { if (await change(pickup.id, 'PICKED_UP', code)) setPickup(null) }} />
        </Dialog>
      )}
    </>
  )
}

export function MyStocks({ me }) {
  const { state, pharmacy, picker } = useMyPharmacy(me)
  return (
    <Page title="Stocks" intro={pharmacy?.name} action={picker}>
      <Loaded state={state} empty={NO_PHARMACY}>{() => <Stocks key={pharmacy.id} pharmacyId={pharmacy.id} />}</Loaded>
    </Page>
  )
}

const PRICE = { name: 'price', label: 'Prix de vente (DT)', type: 'number', min: 0.001, step: 0.001 }
const THRESHOLD = { name: 'alertThreshold', label: "Seuil d'alerte", type: 'number', min: 0 }

function Stocks({ pharmacyId }) {
  const run = useToast()
  const [dialog, setDialog] = useState(null)
  const stocks = useLoad(() => api(`/stocks?pharmacyId=${pharmacyId}`), [pharmacyId])
  const medicines = useLoad(async () => (await api('/medicines?size=100')).content)
  const missing = medicines.data?.filter((m) => !stocks.data?.some((s) => s.medicineId === m.id)) ?? []
  const save = async (action, success) => {
    if (await run(action, success)) {
      setDialog(null)
      stocks.reload()
    }
  }
  return (
    <>
      <p><button className="btn" disabled={missing.length === 0} onClick={() => setDialog({ type: 'add' })}>Ajouter un médicament</button></p>
      <Loaded state={stocks} empty="Votre stock est vide. Ajoutez un premier médicament.">
        {(list) => (
          <ul className="rows">
            {list.map((s) => (
              <li key={s.id}>
                <div><b>{s.medicineName}</b><span className="muted">Seuil d'alerte : {s.alertThreshold}</span></div>
                <StockTag stock={s} />
                <b className="price">{price(s.price)}</b>
                <div className="actions">
                  <button className="btn" onClick={() => setDialog({ type: 'restock', stock: s })}>Réapprovisionner</button>
                  <button className="btn btn-quiet" onClick={() => setDialog({ type: 'edit', stock: s })}>Modifier</button>
                  <button className="btn btn-quiet" onClick={() => setDialog({ type: 'delete', stock: s })}>Supprimer</button>
                </div>
              </li>
            ))}
          </ul>
        )}
      </Loaded>
      {dialog?.type === 'add' && (
        <Dialog title="Ajouter un médicament" onClose={() => setDialog(null)}>
          <Form submit="Ajouter" initial={{ quantity: 10, alertThreshold: 5 }}
            fields={[
              { name: 'medicineId', label: 'Médicament', type: 'number', options: missing.map((m) => [m.id, m.name]) },
              { name: 'quantity', label: 'Quantité', type: 'number', min: 0 }, PRICE, THRESHOLD,
            ]}
            onSubmit={(values) => save(() => api('/stocks', { method: 'POST', body: { pharmacyId, ...values } }), 'Médicament ajouté au stock.')} />
        </Dialog>
      )}
      {dialog?.type === 'restock' && (
        <Dialog title={`Réapprovisionner ${dialog.stock.medicineName}`} onClose={() => setDialog(null)}>
          <p>Les patients qui attendent ce médicament seront prévenus.</p>
          <Form submit="Réapprovisionner" initial={{ quantity: 10, reference: 'BL-001' }}
            fields={[{ name: 'quantity', label: 'Quantité reçue', type: 'number', min: 1 }, { name: 'reference', label: 'Bon de livraison', maxLength: 100 }]}
            onSubmit={(values) => save(() => api(`/stocks/${dialog.stock.id}/movements`, { method: 'POST', body: { type: 'RESTOCK', ...values } }), 'Stock mis à jour.')} />
        </Dialog>
      )}
      {dialog?.type === 'edit' && (
        <Dialog title={`Modifier ${dialog.stock.medicineName}`} onClose={() => setDialog(null)}>
          <Form submit="Enregistrer" initial={dialog.stock} fields={[PRICE, THRESHOLD]}
            onSubmit={(values) => save(() => api(`/stocks/${dialog.stock.id}`, { method: 'PATCH', body: values }), 'Modifications enregistrées.')} />
        </Dialog>
      )}
      {dialog?.type === 'delete' && (
        <Dialog title={`Supprimer ${dialog.stock.medicineName} ?`} onClose={() => setDialog(null)}>
          <p>La ligne de stock et son historique seront supprimés définitivement.</p>
          <button className="btn btn-danger" onClick={() => save(() => api(`/stocks/${dialog.stock.id}`, { method: 'DELETE' }), 'Ligne de stock supprimée.')}>Supprimer</button>
        </Dialog>
      )}
    </>
  )
}

export function MyPharmacy({ me }) {
  const run = useToast()
  const [creating, setCreating] = useState(false)
  const { state } = useMyPharmacy(me)
  return (
    <Page title="Ma pharmacie" action={<button className="btn btn-quiet" onClick={() => setCreating(true)}>Créer une pharmacie</button>}>
      <Loaded state={state} empty="Vous n'avez pas encore de pharmacie.">
        {(list) => (
          <ul className="cards">
            {list.map((p) => (
              <li key={p.id} className="card">
                <header><b>{p.name}</b><span className={`tag ${p.active ? 'tag-ok' : 'tag-wait'}`}>{p.active ? 'Validée' : 'En attente de validation'}</span></header>
                <p>{p.address}, {p.city}<br />{p.phone}</p>
                <footer>
                  <span>{p.onDuty ? 'De garde aujourd’hui' : "N'est pas de garde"}</span>
                  <button className="btn" onClick={async () => {
                    await run(() => api(`/pharmacies/${p.id}`, { method: 'PATCH', body: { onDuty: !p.onDuty } }), p.onDuty ? 'Garde terminée.' : 'Garde déclarée.')
                    state.reload()
                  }}>{p.onDuty ? 'Terminer la garde' : 'Déclarer une garde'}</button>
                </footer>
              </li>
            ))}
          </ul>
        )}
      </Loaded>
      {creating && (
        <Dialog title="Créer une pharmacie" onClose={() => setCreating(false)}>
          <p>Un administrateur doit la valider avant qu'elle soit active.</p>
          <Form submit="Créer la pharmacie" initial={{ city: 'Tunis', latitude: 36.8, longitude: 10.18 }}
            fields={[
              { name: 'name', label: 'Nom', maxLength: 150 }, { name: 'address', label: 'Adresse', maxLength: 255 },
              { name: 'city', label: 'Ville', maxLength: 100 }, { name: 'phone', label: 'Téléphone', type: 'tel', minLength: 8, maxLength: 20 },
              { name: 'latitude', label: 'Latitude', type: 'number', min: -90, max: 90, step: 'any' },
              { name: 'longitude', label: 'Longitude', type: 'number', min: -180, max: 180, step: 'any' },
              { name: 'onDuty', label: 'De garde', type: 'checkbox' },
            ]}
            onSubmit={async (values) => {
              if (await run(() => api('/pharmacies', { method: 'POST', body: { ...values, pharmacistUsername: me.name } }), 'Pharmacie créée, en attente de validation.')) {
                setCreating(false)
                state.reload()
              }
            }} />
        </Dialog>
      )}
    </Page>
  )
}
