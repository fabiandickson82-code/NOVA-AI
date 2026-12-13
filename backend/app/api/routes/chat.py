from datetime import datetime, timezone

from fastapi import APIRouter, Depends, HTTPException

from app.api.routes.conversations import _active_token_entitlement
from app.core.auth import get_current_user
from app.core.database import get_connection
from app.providers.openai_compatible import (
    ProviderNotConfiguredError,
    ProviderRequestError,
    generate_reply,
)
from app.schemas.chat import ChatRequest, ChatResponse

router = APIRouter(tags=["chat"])


@router.post("/chat", response_model=ChatResponse)
async def create_chat(request: ChatRequest, user=Depends(get_current_user)) -> ChatResponse:
    timestamp = datetime.now(timezone.utc).isoformat()
    with get_connection() as connection:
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

    try:
        reply, model = await generate_reply(request.message.strip())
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

    with get_connection() as connection:
        connection.execute(
            """INSERT INTO ai_usage
               (user_id, model_id, prompt_tokens, completion_tokens, total_tokens,
                usage_reported, estimated_cost, created_at)
               VALUES (?, ?, ?, ?, ?, ?, NULL, ?)""",
            (
                user["id"], str(model),
                usage.get("prompt_tokens") if usage else None,
                usage.get("completion_tokens") if usage else None,
                usage.get("total_tokens") if usage else None,
                1 if usage and usage.get("total_tokens") is not None else 0,
                datetime.now(timezone.utc).isoformat(),
            ),
        )
    return ChatResponse(reply=reply, model=str(model))
