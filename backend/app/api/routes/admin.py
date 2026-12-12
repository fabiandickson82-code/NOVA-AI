from fastapi import APIRouter, Depends
from app.core.auth import get_current_user
from app.core.config import settings
from app.core.database import get_connection
from fastapi import HTTPException

router = APIRouter(prefix="/admin", tags=["admin"])


def require_admin(user=Depends(get_current_user)):
    if user["id"] not in settings.admin_user_ids and (user.get("email") or "").lower() not in settings.admin_emails:
        raise HTTPException(status_code=403, detail="Administrator access required.")
    return user


@router.get("/overview")
def admin_overview(_admin=Depends(require_admin)):
    with get_connection() as connection:
        users = connection.execute("SELECT COUNT(*) AS total FROM users").fetchone()["total"]
        conversations = connection.execute("SELECT COUNT(*) AS total FROM conversations").fetchone()["total"]
        messages = connection.execute("SELECT COUNT(*) AS total FROM messages").fetchone()["total"]
        sessions = connection.execute("SELECT COUNT(*) AS total FROM sessions WHERE expires_at > datetime('now')").fetchone()["total"]
        latest_users = connection.execute(
            "SELECT id, username, email, created_at FROM users ORDER BY created_at DESC LIMIT 50"
        ).fetchall()
    return {
        "metrics": {"users": users, "conversations": conversations, "messages": messages, "sessions": sessions},
        "users": [dict(row) for row in latest_users],
    }
