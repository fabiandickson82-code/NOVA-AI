import hashlib
import hmac
import re
from datetime import datetime, timezone
from uuid import uuid4

from fastapi import APIRouter, Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials
from pydantic import BaseModel, Field, field_validator

from app.core.auth import bearer, create_session, get_current_user, hash_token
from app.core.database import get_connection
from app.core.config import settings

router = APIRouter(prefix="/auth", tags=["authentication"])


def password_hash(password: str, salt: bytes | None = None) -> str:
    salt = salt or __import__("secrets").token_bytes(16)
    digest = hashlib.pbkdf2_hmac("sha256", password.encode("utf-8"), salt, 310000)
    return salt.hex() + "$" + digest.hex()


def verify_password(password: str, stored: str) -> bool:
    try:
        salt_hex, digest_hex = stored.split("$", 1)
        expected = bytes.fromhex(digest_hex)
        actual = hashlib.pbkdf2_hmac("sha256", password.encode("utf-8"), bytes.fromhex(salt_hex), 310000)
        return hmac.compare_digest(actual, expected)
    except (ValueError, TypeError):
        return False


class Credentials(BaseModel):
    username: str = Field(min_length=3, max_length=254)
    email: str | None = None
    password: str = Field(min_length=10, max_length=128)

    @field_validator("email")
    @classmethod
    def clean_email(cls, value: str | None) -> str | None:
        if value is None:
            return None
        value = value.strip().lower()
        if not re.fullmatch(r"[^\s@]+@[^\s@]+\.[^\s@]+", value):
            raise ValueError("Enter a valid email address.")
        return value

    @field_validator("username")
    @classmethod
    def clean_username(cls, value: str) -> str:
        value = value.strip()
        if not re.fullmatch(r"[A-Za-z0-9_.@+-]+", value):
            raise ValueError("Enter a valid username or email address.")
        return value


@router.post("/register")
def register(request: Credentials):
    if not request.email:
        raise HTTPException(status_code=422, detail="Email address is required to create an account.")
    user_id = str(uuid4())
    created = datetime.now(timezone.utc).isoformat()
    try:
        with get_connection() as connection:
            connection.execute(
                "INSERT INTO users (id, username, email, password_hash, created_at) VALUES (?, ?, ?, ?, ?)",
                (user_id, request.username, request.email, password_hash(request.password), created),
            )
    except Exception as exc:
        if "UNIQUE constraint failed" in str(exc):
            raise HTTPException(status_code=409, detail="That username or email is already registered.") from exc
        raise
    token, expires = create_session(user_id)
    return {"access_token": token, "token_type": "bearer", "expires_at": expires, "user": {"id": user_id, "username": request.username}}


@router.post("/login")
def login(request: Credentials):
    with get_connection() as connection:
        user = connection.execute(
            "SELECT id, username, email, password_hash, is_active FROM users WHERE username=? COLLATE NOCASE OR email=? COLLATE NOCASE",
            (request.username, request.username),
        ).fetchone()
    if user is None or not verify_password(request.password, user["password_hash"]):
        raise HTTPException(status_code=401, detail="Incorrect username or password.")
    if not user["is_active"]:
        raise HTTPException(status_code=403, detail="This account has been suspended. Contact an administrator.")
    token, expires = create_session(user["id"])
    return {"access_token": token, "token_type": "bearer", "expires_at": expires, "user": {"id": user["id"], "username": user["username"]}}


@router.get("/me")
def me(user=Depends(get_current_user)):
    return {"user": {**user, "is_admin": user["id"] in settings.admin_user_ids or (user.get("email") or "").lower() in settings.admin_emails}}


@router.post("/logout")
def logout(
    user=Depends(get_current_user),
    credentials: HTTPAuthorizationCredentials = Depends(bearer),
):
    with get_connection() as connection:
        connection.execute(
            "DELETE FROM sessions WHERE token_hash=?",
            (hash_token(credentials.credentials),),
        )
    return {"status": "signed_out"}
