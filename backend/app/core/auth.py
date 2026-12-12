import hashlib
import secrets
from datetime import datetime, timedelta, timezone

from fastapi import Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

from app.core.database import get_connection

bearer = HTTPBearer(auto_error=False)
TOKEN_TTL_HOURS = 24 * 7


def utc_now() -> datetime:
    return datetime.now(timezone.utc)


def hash_token(token: str) -> str:
    return hashlib.sha256(token.encode("utf-8")).hexdigest()


def get_current_user(credentials: HTTPAuthorizationCredentials | None = Depends(bearer)):
    if credentials is None or credentials.scheme.lower() != "bearer":
        raise HTTPException(status_code=401, detail="Sign in to continue.")
    token_hash = hash_token(credentials.credentials)
    now = utc_now().isoformat()
    with get_connection() as connection:
        row = connection.execute(
            """SELECT users.id, users.username, users.email, users.is_active FROM sessions
               JOIN users ON users.id=sessions.user_id
               WHERE sessions.token_hash=? AND sessions.expires_at>?""",
            (token_hash, now),
        ).fetchone()
    if row is None:
        raise HTTPException(status_code=401, detail="Session is invalid or expired. Sign in again.")
    if not row["is_active"]:
        raise HTTPException(status_code=403, detail="This account has been suspended. Contact an administrator.")
    return {"id": row["id"], "username": row["username"], "email": row["email"], "is_active": bool(row["is_active"])}


def create_session(user_id: str) -> tuple[str, str]:
    token = secrets.token_urlsafe(40)
    created = utc_now()
    expires = created + timedelta(hours=TOKEN_TTL_HOURS)
    with get_connection() as connection:
        connection.execute(
            "INSERT INTO sessions (token_hash, user_id, expires_at, created_at) VALUES (?, ?, ?, ?)",
            (hash_token(token), user_id, expires.isoformat(), created.isoformat()),
        )
    return token, expires.isoformat()
