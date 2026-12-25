from dataclasses import dataclass, field
from uuid import UUID

import jwt
from fastapi import HTTPException, Request


@dataclass(frozen=True)
class Identity:
    user_id: UUID
    role: str
    token: str = field(repr=False)

    def headers(self):
        return {"Authorization": "Bearer " + self.token, "X-User-Id": str(self.user_id),
                "X-User-Role": self.role}


async def authenticated(request: Request) -> Identity:
    scheme, _, raw = request.headers.get("authorization", "").partition(" ")
    try:
        if scheme.lower() != "bearer" or len(request.headers.getlist("authorization")) != 1:
            raise ValueError()
        claims = jwt.decode(raw, request.app.state.settings.jwt_secret, algorithms=["HS256"],
                            issuer="veripay", options={"require": ["sub", "role", "token_type", "exp"]})
        identity = Identity(UUID(claims["sub"]), claims["role"], raw)
        if (claims["token_type"] != "access" or identity.role not in ("ROLE_USER", "ROLE_ADMIN")
                or str(identity.user_id) != claims["sub"]):
            raise ValueError()
    except (jwt.InvalidTokenError, ValueError, TypeError, AttributeError):
        raise HTTPException(401, "Invalid access token", headers={"WWW-Authenticate": "Bearer"}) from None
    for name, value in (("X-User-Id", str(identity.user_id)), ("X-User-Role", identity.role)):
        supplied = request.headers.getlist(name)
        if supplied and supplied != [value]:
            raise HTTPException(403, "Identity mismatch")
    return identity
