import { api } from '../api'
import { Loaded, Page, date, useLoad, useToast } from '../ui'

export function Pharmacies() {
  const run = useToast()
  const pharmacies = useLoad(async () => (await api('/pharmacies')).sort((a, b) => a.active - b.active || a.id - b.id))
  return (
    <Page title="Pharmacies" intro="Validez les nouvelles pharmacies pour que les patients puissent y réserver.">
      <Loaded state={pharmacies} empty="Aucune pharmacie.">
        {(list) => (
          <ul className="rows">
            {list.map((p) => (
              <li key={p.id}>
                <div><b>{p.name}</b><span className="muted">{p.address}, {p.city} · {p.pharmacistUsername}</span></div>
                <span className={`tag ${p.active ? 'tag-ok' : 'tag-wait'}`}>{p.active ? 'Validée' : 'À valider'}</span>
                <div className="actions">
                  <button className={`btn ${p.active ? 'btn-quiet' : ''}`} onClick={async () => {
                    await run(() => api(`/pharmacies/${p.id}`, { method: 'PATCH', body: { active: !p.active } }), p.active ? 'Pharmacie désactivée.' : 'Pharmacie validée.')
                    pharmacies.reload()
                  }}>{p.active ? 'Désactiver' : 'Valider'}</button>
                </div>
              </li>
            ))}
          </ul>
        )}
      </Loaded>
    </Page>
  )
}

const EVENTS = {
  'reservation.created': 'Réservations créées', 'reservation.accepted': 'Réservations acceptées', 'reservation.refused': 'Réservations refusées',
  'reservation.ready': 'Réservations prêtes', 'reservation.picked_up': 'Réservations retirées', 'reservation.cancelled': 'Réservations annulées',
  'reservation.updated': 'Réservations modifiées', 'reservation.expired': 'Réservations expirées', 'stock.replenished': 'Réapprovisionnements',
  'stock.released': 'Stocks rendus', 'alert.triggered': 'Alertes déclenchées', 'pharmacy.created': 'Pharmacies créées',
  'pharmacy.validated': 'Pharmacies validées', 'pharmacy.deactivated': 'Pharmacies désactivées', 'pharmacy.updated': 'Pharmacies modifiées',
  'pharmacy.deleted': 'Pharmacies supprimées', 'pharmacy.onduty.changed': 'Gardes modifiées',
}

export function Dashboard() {
  const stats = useLoad(() => api('/statistics'), [], 10_000)
  const events = useLoad(() => api('/events'), [], 10_000)
  return (
    <Page title="Statistiques" intro="Activité de la plateforme, d'après les événements reçus par RabbitMQ.">
      <Loaded state={stats}>
        {(s) => {
          const types = Object.entries(s.eventsByType)
          const max = Math.max(1, ...types.map(([, n]) => n))
          return (
            <>
              <dl className="figures">
                {[['Événements', s.events], ['Notifications', s.notifications], ['Non lues', s.unread], ['Conversations', s.conversations], ['Messages', s.messages]]
                  .map(([label, value]) => <div key={label}><dt>{label}</dt><dd>{value}</dd></div>)}
              </dl>
              {types.length > 0 && (
                <>
                  <h2>Événements par type</h2>
                  <ul className="bars">
                    {types.map(([type, n]) => (
                      <li key={type}><span>{EVENTS[type] ?? type}</span><i style={{ width: `${(n / max) * 100}%` }} /><b>{n}</b></li>
                    ))}
                  </ul>
                </>
              )}
            </>
          )
        }}
      </Loaded>
      <h2>Journal des événements</h2>
      <Loaded state={events} empty="Aucun événement reçu. Faites une réservation pour en voir un.">
        {(list) => (
          <div className="table">
            <table>
              <thead><tr><th>Reçu le</th><th>Événement</th><th>Service</th><th>Contenu</th></tr></thead>
              <tbody>
                {list.slice(0, 30).map((e) => (
                  <tr key={e.id}>
                    <td>{date(e.receivedAt)}</td><td><code>{e.eventType}</code></td><td>{e.source}</td>
                    <td><details><summary>Voir</summary><pre>{JSON.stringify(e.payload, null, 2)}</pre></details></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Loaded>
    </Page>
  )
}
