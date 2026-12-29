import { keycloak, login } from './auth'

/** Appelle la Gateway, avec le jeton si l'utilisateur est connecté. */
export async function api(path, { method = 'GET', body } = {}) {
  const headers = {}
  if (keycloak.authenticated) {
    try {
      await keycloak.updateToken(30) // renouvelle le jeton s'il expire dans moins de 30 s
    } catch {
      login()
      throw new Error('Votre session a expiré.')
    }
    headers.Authorization = `Bearer ${keycloak.token}`
  }
  if (body) headers['Content-Type'] = 'application/json'

  let response
  try {
    response = await fetch(`/api/v1${path}`, { method, headers, body: body && JSON.stringify(body) })
  } catch {
    throw new Error('La Gateway ne répond pas. Vérifiez votre connexion.')
  }
  const text = await response.text()
  const data = text ? safeJson(text) : null
  if (!response.ok) throw new Error(errorMessage(response.status, data))
  return data
}

function safeJson(text) {
  try {
    return JSON.parse(text)
  } catch {
    return null
  }
}

/** Problem Details (Spring), message de la Gateway, ou texte par défaut. */
function errorMessage(status, data) {
  if (data?.errors) return Object.values(data.errors).join(' ')
  if (typeof data?.detail === 'string') return data.detail
  if (typeof data?.message === 'string' && data.message) return data.message
  return {
    401: 'Connectez-vous pour continuer.',
    403: "Vous n'avez pas accès à cette action.",
    404: 'Élément introuvable.',
    502: 'La Gateway ne répond pas, réessayez dans un instant.',
    504: 'Le service met trop de temps à répondre, réessayez.',
  }[status] ?? `Une erreur est survenue (code ${status}).`
}
