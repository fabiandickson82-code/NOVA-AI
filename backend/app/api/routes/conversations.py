from datetime import datetime, timezone
from uuid import uuid4

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field, field_validator

from app.core.auth import get_current_user
from app.core.database import get_connection
from app.api.routes.memory import get_memory_context
from app.providers.openai_compatible import (
    ProviderNotConfiguredError,
    ProviderRequestError,
    generate_reply,
)

router = APIRouter(prefix="/conversations", tags=["conversations"])


def now() -> str:
    return datetime.now(timezone.utc).isoformat()


def _active_token_entitlement(connection, user_id: str, timestamp: str):
    """Return the current plan cap and usage window, or None when no active plan exists."""
    row = connection.execute(
        """SELECT s.id, s.created_at, s.starts_at, s.ends_at, p.token_limit
           FROM user_subscriptions s
           JOIN subscription_plans p ON p.id=s.plan_id
           WHERE s.user_id=? AND s.status='active'
             AND (s.starts_at IS NULL OR s.starts_at<=?)
             AND (s.ends_at IS NULL OR s.ends_at>?)
           ORDER BY s.created_at DESC LIMIT 1""",
        (user_id, timestamp, timestamp),
    ).fetchone()
    if row is None or row["token_limit"] is None:
        return None
    window_start = row["starts_at"] or row["created_at"]
    totals = connection.execute(
        """SELECT COALESCE(SUM(total_tokens),0) AS tokens_used,
                  COALESCE(SUM(CASE WHEN usage_reported=0 OR total_tokens IS NULL THEN 1 ELSE 0 END),0) AS unmetered_requests
           FROM ai_usage WHERE user_id=? AND created_at>=?""",
        (user_id, window_start),
    ).fetchone()
    return {
        "token_limit": int(row["token_limit"]),
        "tokens_used": int(totals["tokens_used"] or 0),
        "unmetered_requests": int(totals["unmetered_requests"] or 0),
    }


class CreateConversationRequest(BaseModel):
    title: str = Field(default="New conversation", min_length=1, max_length=120)


class MessageRequest(BaseModel):
    message: str = Field(min_length=1, max_length=12000)

    @field_validator("message")
    @classmethod
    def clean_message(cls, value: str) -> str:
        value = value.strip()
        if not value:
            raise ValueError("Message cannot be blank.")
        return value


@router.post("")
def create_conversation(request: CreateConversationRequest, user=Depends(get_current_user)):
    conversation_id = str(uuid4())
    timestamp = now()
    with get_connection() as connection:
        connection.execute(
            "INSERT INTO conversations (id, user_id, title, created_at, updated_at) VALUES (?, ?, ?, ?, ?)",
            (conversation_id, user["id"], request.title.strip() or "New conversation", timestamp, timestamp),
        )
    return {"id": conversation_id, "title": request.title, "created_at": timestamp, "updated_at": timestamp}


@router.get("")
def list_conversations(user=Depends(get_current_user)):
    with get_connection() as connection:
        rows = connection.execute(
            """SELECT c.id, c.title, c.created_at, c.updated_at,
                      (SELECT content FROM messages m WHERE m.conversation_id=c.id
                       ORDER BY m.id DESC LIMIT 1) AS last_message
               FROM conversations c WHERE c.user_id=? ORDER BY c.updated_at DESC""",
            (user["id"],),
        ).fetchall()
    return {"conversations": [dict(row) for row in rows]}


@router.get("/{conversation_id}")
def get_conversation(conversation_id: str, user=Depends(get_current_user)):
    with get_connection() as connection:
        conversation = connection.execute(
            "SELECT id, title, created_at, updated_at FROM conversations WHERE id=? AND user_id=?",
            (conversation_id, user["id"]),
        ).fetchone()
        if conversation is None:
            raise HTTPException(status_code=404, detail="Conversation not found.")
        messages = connection.execute(
            "SELECT id, role, content, model, created_at FROM messages WHERE conversation_id=? ORDER BY id",
            (conversation_id,),
        ).fetchall()
    return {"conversation": dict(conversation), "messages": [dict(row) for row in messages]}


@router.post("/{conversation_id}/messages")
async def add_message(conversation_id: str, request: MessageRequest, user=Depends(get_current_user)):
    timestamp = now()
    with get_connection() as connection:
        exists = connection.execute(
            "SELECT id, title FROM conversations WHERE id=? AND user_id=?", (conversation_id, user["id"])
        ).fetchone()
        if exists is None:
            raise HTTPException(status_code=404, detail="Conversation not found.")
        entitlement = _active_token_entitlement(connection, user["id"], timestamp)

    if entitlement is not None:
        if entitlement["unmetered_requests"]:
            raise HTTPException(
                status_code=503,
                detail="NOVA cannot verify token usage for your capped plan because a previous provider response omitted usage metadata. Contact an administrator or use a plan without a token cap.",
            )
        if entitlement["tokens_used"] >= entitlement["token_limit"]:
            raise HTTPException(
                status_code=429,
                detail="Your plan's token limit has been reached. Upgrade your plan or wait for the next subscription period.",
                headers={"Retry-After": "3600"},
            )

    with get_connection() as connection:
        previous_messages = connection.execute(
            "SELECT role, content FROM messages WHERE conversation_id=? ORDER BY id",
            (conversation_id,),
        ).fetchall()
    history = [{"role": item["role"], "content": item["content"]} for item in previous_messages[-20:]]
    saved_memory_context = get_memory_context(user["id"])
    if saved_memory_context:
        history.insert(0, {"role": "system", "content": saved_memory_context})

    try:
        reply, model = await generate_reply(request.message, history=history)
        usage = getattr(model, "usage", None)
    except ProviderNotConfiguredError:
        raise HTTPException(
            status_code=503,
            detail="AI provider is not configured. Set the server-side NOVA_AI provider environment variables.",
        )
    except ProviderRequestError:
        raise HTTPException(
            status_code=502,
            detail="The AI provider could not complete this request. Please try again.",
        )

    estimated_cost = None
    if usage and usage.get("prompt_tokens") is not None and usage.get("completion_tokens") is not None:
        with get_connection() as connection:
            pricing = connection.execute(
                "SELECT input_cost_per_1m, output_cost_per_1m FROM ai_model_pricing WHERE model_id=?",
                (str(model),),
            ).fetchone()
        if pricing is not None:
            estimated_cost = (
                usage["prompt_tokens"] * pricing["input_cost_per_1m"]
                + usage["completion_tokens"] * pricing["output_cost_per_1m"]
            ) / 1_000_000

    timestamp = now()
    with get_connection() as connection:
        connection.execute(
            "INSERT INTO messages (conversation_id, role, content, model, created_at) VALUES (?, 'user', ?, NULL, ?)",
            (conversation_id, request.message, timestamp),
        )
        connection.execute(
            "INSERT INTO messages (conversation_id, role, content, model, created_at) VALUES (?, 'assistant', ?, ?, ?)",
            (conversation_id, reply, model, timestamp),
        )
        connection.execute(
            "UPDATE conversations SET updated_at=?, title=CASE WHEN title='New conversation' THEN ? ELSE title END WHERE id=?",
            (timestamp, request.message[:60], conversation_id),
        )
        connection.execute(
            """INSERT INTO ai_usage
               (user_id, model_id, prompt_tokens, completion_tokens, total_tokens,
                usage_reported, estimated_cost, created_at)
               VALUES (?, ?, ?, ?, ?, ?, ?, ?)""",
            (
                user["id"], model,
                usage.get("prompt_tokens") if usage else None,
                usage.get("completion_tokens") if usage else None,
                usage.get("total_tokens") if usage else None,
                1 if usage else 0,
                estimated_cost,
                timestamp,
            ),
        )
        updated_entitlement = _active_token_entitlement(connection, user["id"], timestamp)

    quota = None
    if updated_entitlement is not None:
        quota = {
            "token_limit": updated_entitlement["token_limit"],
            "tokens_used": updated_entitlement["tokens_used"],
            "tokens_remaining": max(0, updated_entitlement["token_limit"] - updated_entitlement["tokens_used"]),
        }
    return {
        "conversation_id": conversation_id,
        "reply": reply,
        "model": model,
        "created_at": timestamp,
        "quota": quota,
    }
