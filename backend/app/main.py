from contextlib import asynccontextmanager
from collections import defaultdict, deque
import time

from starlette.middleware.trustedhost import TrustedHostMiddleware

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse

from app.api.routes.auth import router as auth_router
from app.api.routes.admin import router as admin_router
from app.api.routes.chat import router as chat_router
from app.api.routes.conversations import router as conversations_router
from app.api.routes.system import router as system_router
from app.api.routes.usage import router as usage_router
from app.api.routes.subscriptions import router as subscriptions_router
from app.api.routes.documents import router as documents_router
from app.api.routes.code_studio import router as code_router
from app.api.routes.research import router as research_router
from app.api.routes.memory import router as memory_router
from app.api.routes.images import router as images_router
from app.core.config import settings
from app.core.database import initialize_database


@asynccontextmanager
async def lifespan(_app: FastAPI):
    initialize_database()
    yield


app = FastAPI(
    title=settings.app_name,
    version="0.2.0",
    description="NOVA AI server-side API.",
    lifespan=lifespan,
)

# Process-local fallback; use shared Redis/API-gateway throttling for multi-worker production.
_failed_login_attempts: dict[str, deque[float]] = defaultdict(deque)
_LOGIN_WINDOW_SECONDS = 60
_MAX_FAILED_LOGINS = 10


@app.middleware("http")
async def security_headers_and_login_throttle(request, call_next):
    now = time.monotonic()
    client_ip = request.client.host if request.client else "unknown"
    if request.method == "POST" and request.url.path == settings.api_prefix + "/auth/login":
        attempts = _failed_login_attempts[client_ip]
        while attempts and now - attempts[0] > _LOGIN_WINDOW_SECONDS:
            attempts.popleft()
        if len(attempts) >= _MAX_FAILED_LOGINS:
            response = JSONResponse(
                status_code=429,
                content={"detail": "Too many failed sign-in attempts. Try again in one minute."},
                headers={"Retry-After": "60"},
            )
        else:
            response = await call_next(request)
            if response.status_code == 401:
                attempts.append(now)
    else:
        response = await call_next(request)
    response.headers["X-Content-Type-Options"] = "nosniff"
    response.headers["X-Frame-Options"] = "DENY"
    response.headers["Referrer-Policy"] = "strict-origin-when-cross-origin"
    response.headers["Permissions-Policy"] = "camera=(), microphone=(self), geolocation=()"
    if request.url.scheme == "https":
        response.headers["Strict-Transport-Security"] = "max-age=31536000; includeSubDomains"
    return response


if settings.allowed_hosts:
    app.add_middleware(TrustedHostMiddleware, allowed_hosts=list(settings.allowed_hosts))

app.add_middleware(
    CORSMiddleware,
    allow_origins=list(settings.allowed_origins),
    allow_credentials=False,
    allow_methods=["GET", "POST", "PATCH", "PUT", "DELETE"],
    allow_headers=["Content-Type", "Authorization"],
)

app.include_router(auth_router, prefix=settings.api_prefix)
app.include_router(admin_router, prefix=settings.api_prefix)
app.include_router(chat_router, prefix=settings.api_prefix)
app.include_router(conversations_router, prefix=settings.api_prefix)
app.include_router(system_router, prefix=settings.api_prefix)
app.include_router(usage_router, prefix=settings.api_prefix)
app.include_router(subscriptions_router, prefix=settings.api_prefix)
app.include_router(documents_router, prefix=settings.api_prefix)
app.include_router(code_router, prefix=settings.api_prefix)
app.include_router(research_router, prefix=settings.api_prefix)
app.include_router(memory_router, prefix=settings.api_prefix)
app.include_router(images_router, prefix=settings.api_prefix)


@app.get("/health", tags=["system"])
async def health() -> dict[str, str]:
    return {"status": "ok", "service": "nova-ai-api"}
