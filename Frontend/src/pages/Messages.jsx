import { useEffect, useRef, useState } from 'react'
import { api } from '../api'
import { Loaded, Page, date, useLoad, useToast } from '../ui'

export function Messages({ me }) {
  const [selected, setSelected] = useState(null)
  const conversations = useLoad(() => api('/conversations'), [], 5_000)
  const current = conversations.data?.find((c) => c.id === selected) ?? conversations.data?.[0]
  const other = (c) => (c.patientUsername === me.name ? c.pharmacyName : c.patientUsername)
  return (
    <Page title="Messages">
      <Loaded state={conversations} empty={me.role === 'PATIENT'
        ? 'Aucune conversation. Depuis la recherche, écrivez à une pharmacie.'
        : 'Aucun patient ne vous a encore écrit.'}>
        {(list) => (
          <div className="split">
            <ul className="results">
              {list.map((c) => (
                <li key={c.id}>
                  <button aria-current={c.id === current.id} onClick={() => setSelected(c.id)}>
                    <b>{other(c)} {c.unread > 0 && <span className="count">{c.unread}</span>}</b>
                    <span className="muted">{date(c.lastMessageAt)}</span>
                  </button>
                </li>
              ))}
            </ul>
            <Thread key={current.id} id={current.id} title={other(current)} me={me} onChange={conversations.reload} />
          </div>
        )}
      </Loaded>
    </Page>
  )
}

function Thread({ id, title, me, onChange }) {
  const run = useToast()
  const end = useRef()
  const [text, setText] = useState('')
  const messages = useLoad(() => api(`/conversations/${id}/messages`), [id], 5_000)
  const count = messages.data?.length
  // accolades : scrollIntoView renvoie une promesse dans les navigateurs récents, un effet ne doit rien renvoyer
  useEffect(() => { end.current?.scrollIntoView({ block: 'nearest' }) }, [count])

  async function send(event) {
    event.preventDefault()
    if (!text.trim()) return
    if (await run(() => api(`/conversations/${id}/messages`, { method: 'POST', body: { content: text } }))) {
      setText('')
      messages.reload()
      onChange()
    }
  }
  return (
    <section className="thread" aria-label={`Conversation avec ${title}`}>
      <h2>{title}</h2>
      <Loaded state={messages} empty="Aucun message.">
        {(list) => (
          <ol>
            {list.map((m) => (
              <li key={m.id} className={m.sender === me.name ? 'mine' : ''}><p>{m.content}</p><small className="muted">{date(m.sentAt)}</small></li>
            ))}
            <li ref={end} aria-hidden="true" />
          </ol>
        )}
      </Loaded>
      <form onSubmit={send}>
        <input value={text} onChange={(e) => setText(e.target.value)} maxLength={1000} placeholder="Votre message" aria-label="Votre message" />
        <button className="btn" disabled={!text.trim()}>Envoyer</button>
      </form>
    </section>
  )
}
