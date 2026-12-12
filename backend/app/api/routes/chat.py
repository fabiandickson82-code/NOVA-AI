from fastapi import APIRouter, HTTPException

from app.providers.openai_compatible import (
    ProviderNotConfiguredError,
    ProviderRequestError,
    generate_reply,
)
from app.schemas.chat import ChatRequest, ChatResponse

router = APIRouter(tags=["chat"])


@router.post("/chat", response_model=ChatResponse)
async def create_chat(request: ChatRequest) -> ChatResponse:
    try:
        reply, model, _usage = await generate_reply(request.message.strip())
        return ChatResponse(reply=reply, model=model)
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
