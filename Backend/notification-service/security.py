"""Keycloak : vérifie la signature, l'émetteur et l'expiration du jeton, puis lit les rôles."""
from dataclasses import dataclass

import jwt
from fastapi import Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

import config

bearer = HTTPBearer(auto_error=False, description="Jeton JWT Keycloak")
# Clés publiques de Keycloak, gardées en cache
jwk_client = jwt.PyJWKClient(config.KEYCLOAK_JWK_SET_URI, cache_keys=True, timeout=5)


@dataclass
class User:
    username: str
    roles: list[str]
    token: str

    def has_role(self, role: str) -> bool:
        return role in self.roles


def decode(token: str) -> dict:
    key = jwk_client.get_signing_key_from_jwt(token).key
    return jwt.decode(token, key, algorithms=["RS256"], issuer=config.KEYCLOAK_ISSUER,
                      options={"verify_aud": False, "require": ["exp", "iss"]})


def current_user(credentials: HTTPAuthorizationCredentials | None = Depends(bearer)) -> User:
    if credentials is None:
        raise HTTPException(401, "Jeton absent", headers={"WWW-Authenticate": "Bearer"})
    try:
        claims = decode(credentials.credentials)
    except jwt.PyJWKClientConnectionError:
        raise HTTPException(503, "Keycloak est indisponible, réessayez plus tard.")
    except jwt.PyJWTError:
        raise HTTPException(401, "Jeton invalide ou expiré", headers={"WWW-Authenticate": "Bearer"})
    return User(claims.get("preferred_username", ""), claims.get("realm_access", {}).get("roles", []),
                credentials.credentials)


def admin(user: User = Depends(current_user)) -> User:
    if not user.has_role("ADMIN"):
        raise HTTPException(403, "Réservé au rôle ADMIN")
    return user
