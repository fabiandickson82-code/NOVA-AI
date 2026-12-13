from fastapi import APIRouter, Depends, HTTPException
from datetime import datetime, timezone

from pydantic import BaseModel, Field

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


class AIModelCreate(BaseModel):
    name: str
    model_id: str


@router.get("/models")
def list_ai_models(_admin=Depends(require_admin)):
    with get_connection() as connection:
        rows = connection.execute(
            "SELECT id, name, model_id, is_active, created_at FROM ai_models ORDER BY created_at DESC"
        ).fetchall()
    return {"models": [{**dict(row), "is_active": bool(row["is_active"])} for row in rows]}


@router.post("/models")
def create_ai_model(request: AIModelCreate, admin=Depends(require_admin)):
    name = request.name.strip()
    model_id = request.model_id.strip()
    if not name or len(name) > 80 or not model_id or len(model_id) > 160:
        raise HTTPException(status_code=422, detail="Model name and identifier are required (maximum 80 and 160 characters).")
    if any(char.isspace() for char in model_id):
        raise HTTPException(status_code=422, detail="Model identifier cannot contain spaces.")
    from uuid import uuid4
    model_key = uuid4().hex
    with get_connection() as connection:
        try:
            connection.execute(
                "INSERT INTO ai_models (id, name, model_id, is_active, created_at) VALUES (?, ?, ?, 0, ?)",
                (model_key, name, model_id, datetime.now(timezone.utc).isoformat()),
            )
        except Exception as exc:
            if "UNIQUE" in str(exc).upper():
                raise HTTPException(status_code=409, detail="This model identifier is already registered.")
            raise
        connection.execute(
            "INSERT INTO admin_audit_logs (admin_user_id, action, details, created_at) VALUES (?, 'ai_model_added', ?, ?)",
            (admin["id"], "Registered AI model: " + model_id, datetime.now(timezone.utc).isoformat()),
        )
    return {"id": model_key, "name": name, "model_id": model_id, "is_active": False}


@router.patch("/models/{model_id}/activate")
def activate_ai_model(model_id: str, admin=Depends(require_admin)):
    with get_connection() as connection:
        target = connection.execute("SELECT id, model_id FROM ai_models WHERE id=?", (model_id,)).fetchone()
        if target is None:
            raise HTTPException(status_code=404, detail="AI model not found.")
        connection.execute("UPDATE ai_models SET is_active=0")
        connection.execute("UPDATE ai_models SET is_active=1 WHERE id=?", (model_id,))
        connection.execute(
            "INSERT INTO admin_audit_logs (admin_user_id, action, details, created_at) VALUES (?, 'ai_model_activated', ?, ?)",
            (admin["id"], "Activated AI model: " + target["model_id"], datetime.now(timezone.utc).isoformat()),
        )
    return {"id": model_id, "model_id": target["model_id"], "is_active": True}


@router.delete("/models/{model_id}")
def delete_ai_model(model_id: str, admin=Depends(require_admin)):
    with get_connection() as connection:
        target = connection.execute("SELECT model_id, is_active FROM ai_models WHERE id=?", (model_id,)).fetchone()
        if target is None:
            raise HTTPException(status_code=404, detail="AI model not found.")
        if target["is_active"]:
            raise HTTPException(status_code=409, detail="Activate another model before removing the active model.")
        connection.execute("DELETE FROM ai_models WHERE id=?", (model_id,))
        connection.execute(
            "INSERT INTO admin_audit_logs (admin_user_id, action, details, created_at) VALUES (?, 'ai_model_deleted', ?, ?)",
            (admin["id"], "Deleted AI model: " + target["model_id"], datetime.now(timezone.utc).isoformat()),
        )
    return {"id": model_id, "deleted": True}



@router.get("/usage/summary")
def admin_usage_summary(_admin=Depends(require_admin)):
    with get_connection() as connection:
        totals = connection.execute(
            """SELECT COUNT(*) AS requests,
                      COALESCE(SUM(total_tokens), 0) AS total_tokens,
                      COALESCE(SUM(estimated_cost), 0) AS estimated_cost,
                      SUM(CASE WHEN usage_reported=1 THEN 1 ELSE 0 END) AS metered_requests
               FROM ai_usage"""
        ).fetchone()
        by_user = connection.execute(
            """SELECT u.id AS user_id, u.username, u.email,
                      COUNT(a.id) AS requests,
                      COALESCE(SUM(a.total_tokens), 0) AS total_tokens,
                      COALESCE(SUM(a.estimated_cost), 0) AS estimated_cost,
                      SUM(CASE WHEN a.usage_reported=1 THEN 1 ELSE 0 END) AS metered_requests
               FROM users u LEFT JOIN ai_usage a ON a.user_id=u.id
               GROUP BY u.id ORDER BY requests DESC, u.created_at DESC"""
        ).fetchall()
    return {"summary": dict(totals), "users": [dict(row) for row in by_user]}



class ModelPricingUpdate(BaseModel):
    input_cost_per_1m: float = Field(ge=0, le=1000000000)
    output_cost_per_1m: float = Field(ge=0, le=1000000000)


@router.get("/pricing")
def list_model_pricing(_admin=Depends(require_admin)):
    with get_connection() as connection:
        rows = connection.execute(
            "SELECT model_id, input_cost_per_1m, output_cost_per_1m, currency, updated_at FROM ai_model_pricing ORDER BY model_id"
        ).fetchall()
    return {"pricing": [dict(row) for row in rows]}


@router.put("/pricing/{model_id}")
def update_model_pricing(model_id: str, request: ModelPricingUpdate, admin=Depends(require_admin)):
    model_id = model_id.strip()
    if not model_id or len(model_id) > 160 or any(char.isspace() for char in model_id):
        raise HTTPException(status_code=422, detail="A valid model identifier is required.")
    timestamp = datetime.now(timezone.utc).isoformat()
    with get_connection() as connection:
        connection.execute(
            """INSERT INTO ai_model_pricing
               (model_id, input_cost_per_1m, output_cost_per_1m, currency, updated_at)
               VALUES (?, ?, ?, 'TZS', ?)
               ON CONFLICT(model_id) DO UPDATE SET
                 input_cost_per_1m=excluded.input_cost_per_1m,
                 output_cost_per_1m=excluded.output_cost_per_1m,
                 currency='TZS', updated_at=excluded.updated_at""",
            (model_id, request.input_cost_per_1m, request.output_cost_per_1m, timestamp),
        )
        connection.execute(
            "INSERT INTO admin_audit_logs (admin_user_id, action, details, created_at) VALUES (?, 'ai_model_pricing_updated', ?, ?)",
            (admin["id"], "Updated TZS token rates for model: " + model_id, timestamp),
        )
    return {
        "model_id": model_id,
        "input_cost_per_1m": request.input_cost_per_1m,
        "output_cost_per_1m": request.output_cost_per_1m,
        "currency": "TZS",
        "updated_at": timestamp,
    }
