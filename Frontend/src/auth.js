import Keycloak from 'keycloak-js'

export const keycloak = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL ?? 'http://localhost:8180',
  realm: 'medfinder',
  clientId: 'medfinder-front',
})

/** check-sso : retrouve la session Keycloak après un rechargement, sans forcer la connexion. */
export async function startAuth() {
  try {
    await keycloak.init({
      onLoad: 'check-sso',
      pkceMethod: 'S256',
      checkLoginIframe: false,
      messageReceiveTimeout: 5000,
      silentCheckSsoRedirectUri: `${location.origin}/silent-check-sso.html`,
    })
    return true
  } catch (error) {
    console.error('Keycloak indisponible', error)
    return false
  }
}

export const login = () => keycloak.login()
export const logout = () => keycloak.logout({ redirectUri: `${location.origin}/` })

export const user = () =>
  keycloak.authenticated
    ? { name: keycloak.tokenParsed.preferred_username, role: mainRole() }
    : null

function mainRole() {
  return ['ADMIN', 'PHARMACIST', 'PATIENT'].find((role) => keycloak.hasRealmRole(role))
}
