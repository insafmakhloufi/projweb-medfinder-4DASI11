import { Bell, LogOut } from 'lucide-react'
import { Link, NavLink, Navigate, Route, Routes } from 'react-router-dom'
import { api } from './api'
import { login, logout, user } from './auth'
import { Catalogue } from './pages/Catalogue'
import { Dashboard, Pharmacies } from './pages/Admin'
import { Messages } from './pages/Messages'
import { Notifications } from './pages/Notifications'
import { MyAlerts, MyReservations } from './pages/Patient'
import { MyPharmacy, MyStocks, ReceivedReservations } from './pages/Pharmacist'
import { Search } from './pages/Search'
import { ToastProvider, useLoad } from './ui'

const PAGES = {
  PATIENT: [
    ['/reservations', 'Mes réservations', MyReservations],
    ['/alertes', 'Mes alertes', MyAlerts],
    ['/messages', 'Messages', Messages],
  ],
  PHARMACIST: [
    ['/reservations', 'Réservations', ReceivedReservations],
    ['/stocks', 'Stocks', MyStocks],
    ['/pharmacie', 'Ma pharmacie', MyPharmacy],
    ['/messages', 'Messages', Messages],
  ],
  ADMIN: [
    ['/pharmacies', 'Pharmacies', Pharmacies],
    ['/catalogue', 'Catalogue', Catalogue],
    ['/statistiques', 'Statistiques', Dashboard],
  ],
}
const ROLE = { PATIENT: 'Patient', PHARMACIST: 'Pharmacien', ADMIN: 'Administrateur' }

export default function App({ authReady }) {
  const me = user()
  const pages = PAGES[me?.role] ?? []
  return (
    <ToastProvider>
      <header className="topbar">
        <Link to="/" className="brand"><img src="/favicon.svg" alt="" width="30" height="30" /> MedFinder</Link>
        <nav aria-label="Navigation principale">
          <NavLink to="/" end>Rechercher</NavLink>
          {pages.map(([path, label]) => <NavLink key={path} to={path}>{label}</NavLink>)}
        </nav>
        <div className="account">
          {me ? (
            <>
              <NotificationBell />
              <span className="who"><b>{me.name}</b><small>{ROLE[me.role]}</small></span>
              <button className="icon-btn" aria-label="Se déconnecter" title="Se déconnecter" onClick={logout}><LogOut size={20} /></button>
            </>
          ) : (
            <button className="btn" onClick={login} disabled={!authReady}>Se connecter</button>
          )}
        </div>
      </header>
      {!authReady && <p className="banner">La connexion est indisponible : Keycloak ne répond pas. La recherche reste ouverte.</p>}
      <Routes>
        <Route path="/" element={<Search me={me} />} />
        {me && <Route path="/notifications" element={<Notifications />} />}
        {pages.map(([path, , Component]) => <Route key={path} path={path} element={<Component me={me} />} />)}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </ToastProvider>
  )
}

function NotificationBell() {
  const { data } = useLoad(() => api('/notifications?read=false'), [], 10_000)
  const count = data?.length ?? 0
  return (
    <NavLink to="/notifications" className="icon-btn bell" aria-label={`Notifications, ${count} non lues`}>
      <Bell size={20} />
      {count > 0 && <span className="count">{count > 99 ? '99+' : count}</span>}
    </NavLink>
  )
}
