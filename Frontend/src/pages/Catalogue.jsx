import { useState } from 'react'
import { api } from '../api'
import { Dialog, Form, Loaded, Page, price, useLoad, useToast } from '../ui'
import { FORMS } from './Search'

export function Catalogue() {
  const run = useToast()
  const [dialog, setDialog] = useState(null)
  const medicines = useLoad(async () => (await api('/medicines?size=100')).content)
  const categories = useLoad(() => api('/categories'))
  const save = async (path, method, body, success) => {
    if (await run(() => api(path, { method, body }), success)) {
      setDialog(null)
      medicines.reload()
      categories.reload()
    }
  }
  const { type, item } = dialog ?? {}
  return (
    <Page title="Catalogue" action={<button className="btn" disabled={!categories.data?.length} onClick={() => setDialog({ type: 'medicine' })}>Ajouter un médicament</button>}>
      <Loaded state={medicines} empty="Le catalogue est vide.">
        {(list) => (
          <ul className="rows">
            {list.map((m) => (
              <li key={m.id}>
                <div><b>{m.name}</b><span className="muted">{m.activeIngredient} · {FORMS[m.form]} · {m.manufacturer} · {m.category.name}</span></div>
                {m.prescriptionRequired ? <span className="tag tag-wait">Sur ordonnance</span> : <span />}
                <b className="price">{price(m.price)}</b>
                <div className="actions">
                  <button className="btn btn-quiet" onClick={() => setDialog({ type: 'medicine', item: m })}>Modifier</button>
                  <button className="btn btn-quiet" onClick={() => setDialog({ type: 'delete', item: m, path: `/medicines/${m.id}` })}>Supprimer</button>
                </div>
              </li>
            ))}
          </ul>
        )}
      </Loaded>

      <header className="page-head section">
        <h2>Catégories</h2>
        <button className="btn btn-quiet" onClick={() => setDialog({ type: 'category' })}>Ajouter une catégorie</button>
      </header>
      <Loaded state={categories} empty="Aucune catégorie. Ajoutez-en une avant de créer un médicament.">
        {(list) => (
          <ul className="rows">
            {list.map((c) => (
              <li key={c.id}>
                <div><b>{c.name}</b></div>
                <div className="actions">
                  <button className="btn btn-quiet" onClick={() => setDialog({ type: 'category', item: c })}>Renommer</button>
                  <button className="btn btn-quiet" onClick={() => setDialog({ type: 'delete', item: c, path: `/categories/${c.id}` })}>Supprimer</button>
                </div>
              </li>
            ))}
          </ul>
        )}
      </Loaded>

      {type === 'medicine' && (
        <Dialog title={item ? `Modifier ${item.name}` : 'Ajouter un médicament'} onClose={() => setDialog(null)}>
          <Form submit={item ? 'Enregistrer' : 'Ajouter'} initial={item && { ...item, categoryId: item.category.id }}
            fields={[
              { name: 'name', label: 'Nom', maxLength: 150 }, { name: 'activeIngredient', label: 'Principe actif', maxLength: 150 },
              { name: 'dosage', label: 'Dosage', maxLength: 50 }, { name: 'form', label: 'Forme', options: Object.entries(FORMS) },
              { name: 'manufacturer', label: 'Laboratoire', maxLength: 100 },
              { name: 'price', label: 'Prix de référence (DT)', type: 'number', min: 0.001, step: 0.001 },
              { name: 'categoryId', label: 'Catégorie', type: 'number', options: categories.data.map((c) => [c.id, c.name]) },
              { name: 'prescriptionRequired', label: 'Sur ordonnance', type: 'checkbox' },
            ]}
            onSubmit={(values) => save(item ? `/medicines/${item.id}` : '/medicines', item ? 'PUT' : 'POST', values, item ? 'Médicament modifié.' : 'Médicament ajouté.')} />
        </Dialog>
      )}
      {type === 'category' && (
        <Dialog title={item ? 'Renommer la catégorie' : 'Ajouter une catégorie'} onClose={() => setDialog(null)}>
          <Form submit={item ? 'Renommer' : 'Ajouter'} initial={item} fields={[{ name: 'name', label: 'Nom', maxLength: 100 }]}
            onSubmit={(values) => save(item ? `/categories/${item.id}` : '/categories', item ? 'PUT' : 'POST', values, item ? 'Catégorie renommée.' : 'Catégorie ajoutée.')} />
        </Dialog>
      )}
      {type === 'delete' && (
        <Dialog title={`Supprimer ${item.name} ?`} onClose={() => setDialog(null)}>
          <p>Cette suppression est définitive.</p>
          <button className="btn btn-danger" onClick={() => save(dialog.path, 'DELETE', undefined, 'Suppression effectuée.')}>Supprimer</button>
        </Dialog>
      )}
    </Page>
  )
}
