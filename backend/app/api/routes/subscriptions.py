from datetime import datetime, timedelta, timezone
from uuid import uuid4

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field

from app.core.auth import get_current_user
from app.core.config import settings
from app.core.database import get_connection

router = APIRouter(prefix="/subscriptions", tags=["subscriptions"])


def require_admin(user=Depends(get_current_user)):
    if user["id"] not in settings.admin_user_ids and (user.get("email") or "").lower() not in settings.admin_emails:
        raise HTTPException(status_code=403, detail="Administrator access required.")
    return user


class PlanInput(BaseModel):
    name: str = Field(min_length=2, max_length=80)
    description: str = Field(default="", max_length=500)
    price_tzs: float | None = Field(default=None, ge=0, le=100000000000)
    billing_period: str = Field(default="monthly", pattern="^(monthly|yearly|one_time)$")
    token_limit: int | None = Field(default=None, ge=0)


class SubscriptionStatusInput(BaseModel):
    plan_id: str | None = Field(default=None, min_length=1, max_length=64)
    status: str = Field(pattern="^(active|cancelled|expired|pending)$")
    duration_days: int | None = Field(default=30, ge=1, le=3660)
    payment_reference: str | None = Field(default=None, max_length=160)


def _now():
    return datetime.now(timezone.utc)




def _expire_due_subscriptions(connection, timestamp: str) -> None:
    """Mark time-limited active subscriptions as expired before exposing them."""
    connection.execute(
        """UPDATE user_subscriptions
           SET status='expired', updated_at=?
           WHERE status='active' AND ends_at IS NOT NULL AND ends_at<=?""",
        (timestamp, timestamp),
    )


def _plan(row):
    item = dict(row)
    item["is_active"] = bool(item["is_active"])
    return item


@router.get("/plans")
def list_plans(_user=Depends(get_current_user)):
    with get_connection() as connection:
        rows = connection.execute(
            "SELECT id, name, description, price_tzs, billing_period, token_limit, is_active, created_at, updated_at FROM subscription_plans WHERE is_active=1 ORDER BY price_tzs IS NULL, price_tzs"
        ).fetchall()
    return {"plans": [_plan(row) for row in rows]}


@router.get("/me")
def my_subscription(user=Depends(get_current_user)):
    with get_connection() as connection:
        _expire_due_subscriptions(connection, _now().isoformat())
        row = connection.execute(
            """SELECT s.id, s.status, s.starts_at, s.ends_at, s.payment_reference, s.created_at,
                      p.id AS plan_id, p.name AS plan_name, p.description, p.price_tzs,
                      p.billing_period, p.token_limit
               FROM user_subscriptions s JOIN subscription_plans p ON p.id=s.plan_id
               WHERE s.user_id=? ORDER BY s.created_at DESC LIMIT 1""",
            (user["id"],),
        ).fetchone()
    return {"subscription": dict(row) if row else None}


@router.get("/admin/plans")
def admin_list_plans(_admin=Depends(require_admin)):
    with get_connection() as connection:
        rows = connection.execute(
            "SELECT id, name, description, price_tzs, billing_period, token_limit, is_active, created_at, updated_at FROM subscription_plans ORDER BY created_at DESC"
        ).fetchall()
    return {"plans": [_plan(row) for row in rows]}


@router.post("/admin/plans")
def create_plan(request: PlanInput, admin=Depends(require_admin)):
    now = _now().isoformat()
    plan_id = uuid4().hex
    with get_connection() as connection:
        connection.execute(
            """INSERT INTO subscription_plans
               (id,name,description,price_tzs,billing_period,token_limit,is_active,created_at,updated_at)
               VALUES (?,?,?,?,?,?,1,?,?)""",
            (plan_id, request.name.strip(), request.description.strip(), request.price_tzs,
             request.billing_period, request.token_limit, now, now),
        )
        connection.execute(
            "INSERT INTO admin_audit_logs (admin_user_id,action,details,created_at) VALUES (?,'subscription_plan_created',?,?)",
            (admin["id"], "Created subscription plan: " + request.name.strip(), now),
        )
        row = connection.execute("SELECT * FROM subscription_plans WHERE id=?", (plan_id,)).fetchone()
    return _plan(row)


@router.patch("/admin/plans/{plan_id}")
def update_plan(plan_id: str, request: PlanInput, admin=Depends(require_admin)):
    now = _now().isoformat()
    with get_connection() as connection:
        exists = connection.execute("SELECT id FROM subscription_plans WHERE id=?", (plan_id,)).fetchone()
        if not exists:
            raise HTTPException(status_code=404, detail="Subscription plan not found.")
        connection.execute(
            """UPDATE subscription_plans SET name=?,description=?,price_tzs=?,billing_period=?,
               token_limit=?,updated_at=? WHERE id=?""",
            (request.name.strip(), request.description.strip(), request.price_tzs,
             request.billing_period, request.token_limit, now, plan_id),
        )
        connection.execute(
            "INSERT INTO admin_audit_logs (admin_user_id,action,details,created_at) VALUES (?,'subscription_plan_updated',?,?)",
            (admin["id"], "Updated subscription plan: " + request.name.strip(), now),
        )
        row = connection.execute("SELECT * FROM subscription_plans WHERE id=?", (plan_id,)).fetchone()
    return _plan(row)


@router.patch("/admin/plans/{plan_id}/status")
def set_plan_status(plan_id: str, is_active: bool, admin=Depends(require_admin)):
    now = _now().isoformat()
    with get_connection() as connection:
        result = connection.execute(
            "UPDATE subscription_plans SET is_active=?,updated_at=? WHERE id=?",
            (1 if is_active else 0, now, plan_id),
        )
        if result.rowcount == 0:
            raise HTTPException(status_code=404, detail="Subscription plan not found.")
        connection.execute(
            "INSERT INTO admin_audit_logs (admin_user_id,action,details,created_at) VALUES (?,?,?,?)",
            (admin["id"], "subscription_plan_activated" if is_active else "subscription_plan_deactivated",
             "Plan " + plan_id, now),
        )
    return {"plan_id": plan_id, "is_active": is_active}


@router.get("/admin/users")
def admin_list_subscriptions(_admin=Depends(require_admin)):
    with get_connection() as connection:
        _expire_due_subscriptions(connection, _now().isoformat())
        rows = connection.execute(
            """SELECT s.id,s.user_id,u.username,u.email,s.plan_id,p.name AS plan_name,
                      s.status,s.starts_at,s.ends_at,s.payment_reference,s.created_at
               FROM user_subscriptions s JOIN users u ON u.id=s.user_id
               JOIN subscription_plans p ON p.id=s.plan_id
               ORDER BY s.created_at DESC LIMIT 200"""
        ).fetchall()
    return {"subscriptions": [dict(row) for row in rows]}


@router.post("/admin/users/{user_id}")
def assign_subscription(user_id: str, request: SubscriptionStatusInput, admin=Depends(require_admin)):
    now = _now()
    timestamp = now.isoformat()
    with get_connection() as connection:
        user = connection.execute("SELECT id FROM users WHERE id=?", (user_id,)).fetchone()
        plan = connection.execute("SELECT id,billing_period FROM subscription_plans WHERE id=? AND is_active=1", (request.plan_id or "",)).fetchone()
        if not user:
            raise HTTPException(status_code=404, detail="User not found.")
        if not plan:
            raise HTTPException(status_code=422, detail="A valid active plan_id is required.")
        start = timestamp if request.status == "active" else None
        end = (now + timedelta(days=request.duration_days or 30)).isoformat() if request.status == "active" else None
        sub_id = uuid4().hex
        connection.execute(
            """INSERT INTO user_subscriptions
               (id,user_id,plan_id,status,starts_at,ends_at,payment_reference,created_at,updated_at)
               VALUES (?,?,?,?,?,?,?,?,?)""",
            (sub_id,user_id,plan["id"],request.status,start,end,
             request.payment_reference,
             timestamp,timestamp),
        )
        connection.execute(
            "INSERT INTO admin_audit_logs (admin_user_id,action,target_user_id,details,created_at) VALUES (?,'subscription_assigned',?,?,?)",
            (admin["id"],user_id,"Assigned "+request.status+" subscription for plan "+plan["id"],timestamp),
        )
    return {"id":sub_id,"user_id":user_id,"plan_id":plan["id"],"status":request.status,"starts_at":start,"ends_at":end}


@router.patch("/admin/users/{subscription_id}/status")
def change_subscription_status(subscription_id: str, request: SubscriptionStatusInput, admin=Depends(require_admin)):
    now = _now()
    timestamp = now.isoformat()
    with get_connection() as connection:
        sub = connection.execute("SELECT id,user_id FROM user_subscriptions WHERE id=?", (subscription_id,)).fetchone()
        if not sub:
            raise HTTPException(status_code=404, detail="Subscription not found.")
        starts = timestamp if request.status == "active" else None
        ends = (now + timedelta(days=request.duration_days or 30)).isoformat() if request.status == "active" else None
        connection.execute(
            "UPDATE user_subscriptions SET status=?,starts_at=COALESCE(starts_at,?),ends_at=?,payment_reference=COALESCE(?,payment_reference),updated_at=? WHERE id=?",
            (request.status,starts,ends,request.payment_reference,timestamp,subscription_id),
        )
        connection.execute(
            "INSERT INTO admin_audit_logs (admin_user_id,action,target_user_id,details,created_at) VALUES (?,'subscription_status_changed',?,?,?)",
            (admin["id"],sub["user_id"],"Subscription changed to "+request.status,timestamp),
        )
    return {"id":subscription_id,"status":request.status}
