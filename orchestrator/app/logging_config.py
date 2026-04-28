"""
Shared logging configuration for the orchestrator.

Every log line includes:
  - timestamp, level, logger name
  - request id (uuid4 short) and user id propagated via contextvars

Request id + user id are populated by the TraceMiddleware in main.py on
each incoming HTTP request so downstream calls (run_chat, etc.) emit
correlated logs that the backend can cross-reference via the X-Trace-Id
header returned to the client.
"""
from __future__ import annotations

import logging
import sys
from contextvars import ContextVar

trace_id_var: ContextVar[str] = ContextVar("trace_id", default="-")
user_id_var: ContextVar[str] = ContextVar("user_id", default="-")


class ContextFilter(logging.Filter):
    """Inject trace_id/user_id from contextvars into each LogRecord."""

    def filter(self, record: logging.LogRecord) -> bool:
        record.trace_id = trace_id_var.get()
        record.user_id = user_id_var.get()
        return True


_CONFIGURED = False


def configure() -> None:
    """Idempotent root-logger setup; safe to call from main + uvicorn."""
    global _CONFIGURED
    if _CONFIGURED:
        return
    handler = logging.StreamHandler(sys.stdout)
    handler.setFormatter(
        logging.Formatter(
            "%(asctime)s %(levelname)-5s traceId=%(trace_id)s "
            "uid=%(user_id)s %(name)s - %(message)s"
        )
    )
    handler.addFilter(ContextFilter())

    root = logging.getLogger()
    root.handlers.clear()
    root.addHandler(handler)
    root.setLevel(logging.INFO)

    # quiet noisy libs
    logging.getLogger("httpx").setLevel(logging.WARNING)
    logging.getLogger("openai").setLevel(logging.WARNING)

    _CONFIGURED = True


def audit(action: str, **fields) -> None:
    """Emit a single-line audit record to the dedicated `audit` logger."""
    parts = " ".join(f"{k}={v}" for k, v in fields.items())
    logging.getLogger("audit").info("action=%s %s", action, parts)
