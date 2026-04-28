import logging
import time
import uuid

from fastapi import FastAPI, Request
from fastapi.middleware.cors import CORSMiddleware

from .api.chat import router as chat_router
from .config import settings
from .logging_config import configure as configure_logging, trace_id_var, user_id_var

configure_logging()
log = logging.getLogger(__name__)

app = FastAPI(title="Agent Orchestrator", version="0.1.0")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.middleware("http")
async def trace_and_log(request: Request, call_next):
    """Attach trace/user ids to contextvars and emit access log per request."""
    incoming = request.headers.get("X-Trace-Id")
    trace_id = incoming or uuid.uuid4().hex[:16]
    trace_token = trace_id_var.set(trace_id)
    user_token = user_id_var.set("-")  # updated by route handler once known

    start = time.monotonic()
    status_code = 500
    try:
        response = await call_next(request)
        status_code = response.status_code
        response.headers["X-Trace-Id"] = trace_id
        return response
    except Exception:
        log.exception("unhandled error path=%s method=%s", request.url.path, request.method)
        raise
    finally:
        elapsed_ms = int((time.monotonic() - start) * 1000)
        log.info(
            "http %s %s status=%s elapsedMs=%s",
            request.method,
            request.url.path,
            status_code,
            elapsed_ms,
        )
        trace_id_var.reset(trace_token)
        user_id_var.reset(user_token)


app.include_router(chat_router)


@app.get("/health")
async def health():
    return {
        "status": "ok",
        "model": settings.model_name,
        "llm_enabled": bool(settings.openai_api_key),
    }
