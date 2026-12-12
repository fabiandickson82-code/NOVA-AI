from fastapi import APIRouter, Depends, HTTPException
from datetime import datetime, timezone

from pydantic import BaseModel

from app.core.auth import get_current_user
from app.core.config import settings
from app.core.database import get_connection

router = APIRouter(prefix="/admin", tags=["admin"])


def require_admin(user=Depends(get_current_user)):
    if user["id"] not in settings.admin_user_ids and (user.get("email") or "").lower() not in settings.admin_emails:
        raise HTTPException(status_code=403, detail="Administrator access required.")
    return user


class AccountStatusUpdate(BaseModel):
    is_active: bool


def _is_admin_account(user_id: str, email: str | None) -> bool:
    return user_id in settings.admin_user_ids or (email or "").lower() in settings.admin_emails


@router.get("/overview")
def admin_overview(admin=Depends(require_admin)):
    with get_connection() as connection:
        users = connection.execute("SELECT COUNT(*) AS total FROM users").fetchone()["total"]
        conversations = connection.execute("SELECT COUNT(*) AS total FROM conversations").fetchone()["total"]
        messages = connection.execute("SELECT COUNT(*) AS total FROM messages").fetchone()["total"]
        sessions = connection.execute("SELECT COUNT(*) AS total FROM sessions WHERE expires_at > datetime('now')").fetchone()["total"]
        latest_users = connection.execute(
            "SELECT id, username, email, created_at, is_active FROM users ORDER BY created_at DESC LIMIT 50"
        ).fetchall()
    return {
        "metrics": {"users": users, "conversations": conversations, "messages": messages, "sessions": sessions},
        "current_admin_id": admin["id"],
        "users": [
            {**dict(row), "is_active": bool(row["is_active"]), "is_admin": _is_admin_account(row["id"], row["email"])}
            for row in latest_users
        ],
    }


@router.patch("/users/{user_id}/status")
def update_user_status(user_id: str, request: AccountStatusUpdate, admin=Depends(require_admin)):
    with get_connection() as connection:
        target = connection.execute(
            "SELECT id, email, is_active FROM users WHERE id=?", (user_id,)
        ).fetchone()
        if target is None:
            raise HTTPException(status_code=404, detail="User not found.")
        if target["id"] == admin["id"]:
            raise HTTPException(status_code=400, detail="You cannot suspend your own administrator account.")
        if _is_admin_account(target["id"], target["email"]):
            raise HTTPException(status_code=403, detail="Administrator accounts cannot be changed here.")
        connection.execute(
            "UPDATE users SET is_active=? WHERE id=?",
            (1 if request.is_active else 0, user_id),
        )
        if not request.is_active:
            connection.execute("DELETE FROM sessions WHERE user_id=?", (user_id,))
        connection.execute(
            "INSERT INTO admin_audit_logs (admin_user_id, action, target_user_id, details, created_at) VALUES (?, ?, ?, ?, ?)",
            (admin["id"], "user_activated" if request.is_active else "user_suspended", user_id,
             "Account status changed by administrator.", datetime.now(timezone.utc).isoformat()),
        )
    return {"user_id": user_id, "is_active": request.is_active, "message": "Account activated." if request.is_active else "Account suspended and sessions revoked."}


@router.get("/audit")
def admin_audit_log(limit: int = 50, _admin=Depends(require_admin)):
    limit = max(1, min(limit, 100))
    with get_connection() as connection:
        rows = connection.execute(
            """SELECT logs.id, logs.action, logs.target_user_id, logs.details, logs.created_at,
                      admins.username AS admin_username, targets.username AS target_username
               FROM admin_audit_logs AS logs
               JOIN users AS admins ON admins.id=logs.admin_user_id
               LEFT JOIN users AS targets ON targets.id=logs.target_user_id
               ORDER BY logs.id DESC LIMIT ?""",
            (limit,),
        ).fetchall()
    return {"events": [dict(row) for row in rows]}
