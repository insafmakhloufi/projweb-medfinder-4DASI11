import { Link } from 'react-router-dom'
import { api } from '../api'
import { Loaded, Page, date, useLoad, useToast } from '../ui'

export function Notifications() {
  const run = useToast()
  const notifications = useLoad(() => api('/notifications'), [], 10_000)
  const act = async (path, method) => {
    await run(() => api(path, { method }))
    notifications.reload()
  }
  return (
    <Page title="Notifications" action={notifications.data?.some((n) => !n.read) && (
      <button className="btn btn-quiet" onClick={() => act('/notifications', 'PATCH')}>Tout marquer comme lu</button>
    )}>
      <Loaded state={notifications} empty="Aucune notification pour le moment.">
        {(list) => (
          <ul className="rows">
            {list.map((n) => (
              <li key={n.id} className={n.read ? '' : 'unread'}>
                <div><b>{n.title}</b><span>{n.message}</span><small className="muted">{date(n.createdAt)}</small></div>
                <div className="actions">
                  {n.conversationId && <Link className="btn btn-quiet" to="/messages">Lire</Link>}
                  {!n.read && <button className="btn btn-quiet" onClick={() => act(`/notifications/${n.id}`, 'PATCH')}>Marquer comme lue</button>}
                  {n.read && <button className="btn btn-quiet" onClick={() => act(`/notifications/${n.id}`, 'DELETE')}>Supprimer</button>}
                </div>
              </li>
            ))}
          </ul>
        )}
      </Loaded>
    </Page>
  )
}
