import { api } from '../api'
import { Loaded, Page, Status, date, price, useLoad, useToast } from '../ui'

export function MyReservations() {
  const run = useToast()
  const reservations = useLoad(() => api('/reservations'), [], 10_000)
  return (
    <Page title="Mes réservations" intro="Présentez le code de retrait à la pharmacie quand la réservation est prête.">
      <Loaded state={reservations} empty="Vous n'avez pas encore de réservation. Cherchez un médicament pour commencer.">
        {(list) => (
          <ul className="cards">
            {list.map((r) => (
              <li key={r.id} className="card">
                <header><b>{r.pharmacyName ?? `Pharmacie n°${r.pharmacyId}`}</b><Status value={r.status} /></header>
                <Lines lines={r.lines} />
                <p className="total">Total <b>{price(r.totalAmount)}</b></p>
                {['PENDING', 'ACCEPTED', 'READY'].includes(r.status) && <p className="code"><span>Code de retrait</span><b>{r.pickupCode}</b></p>}
                <footer>
                  <small className="muted">N°{r.id}, {date(r.createdAt)}</small>
                  {r.status === 'PENDING' && (
                    <button className="btn btn-quiet" onClick={async () => {
                      await run(() => api(`/reservations/${r.id}`, { method: 'DELETE' }), 'Réservation annulée.')
                      reservations.reload()
                    }}>Annuler la réservation</button>
                  )}
                </footer>
              </li>
            ))}
          </ul>
        )}
      </Loaded>
    </Page>
  )
}

export function Lines({ lines }) {
  return <ul className="lines">{lines.map((l) => <li key={l.medicineId}><span>{l.quantity} × {l.medicineName}</span><span>{price(l.unitPrice * l.quantity)}</span></li>)}</ul>
}

export function MyAlerts() {
  const run = useToast()
  const alerts = useLoad(() => api('/alerts'), [], 10_000)
  const pharmacies = useLoad(() => api('/pharmacies'))
  const name = (id) => (id === null ? 'Toutes les pharmacies' : pharmacies.data?.find((p) => p.id === id)?.name ?? `Pharmacie n°${id}`)
  return (
    <Page title="Mes alertes" intro="Vous recevez une notification quand le médicament revient en stock.">
      <Loaded state={alerts} empty="Aucune alerte. Sur un médicament en rupture, choisissez « M'alerter ».">
        {(list) => (
          <ul className="rows">
            {list.map((a) => (
              <li key={a.id}>
                <div><b>{a.medicineName}</b><span className="muted">{name(a.pharmacyId)} · {date(a.createdAt)}</span></div>
                <Status value={a.status} />
                <div className="actions">
                  {a.status === 'ACTIVE' && (
                    <button className="btn btn-quiet" onClick={async () => {
                      await run(() => api(`/alerts/${a.id}`, { method: 'DELETE' }), 'Alerte supprimée.')
                      alerts.reload()
                    }}>Supprimer</button>
                  )}
                </div>
              </li>
            ))}
          </ul>
        )}
      </Loaded>
    </Page>
  )
}
