"""
Demo LangChain agent wrapper.

For the template we keep this deliberately simple: a plain chat-completion
call with a system prompt that gives the agent a task-assistant persona.
Extend by adding tools and switching to an AgentExecutor.
"""
import logging
import time
from typing import List
from langchain_core.messages import AIMessage, HumanMessage, SystemMessage
from langchain_openai import ChatOpenAI

from ..config import settings
from ..schemas import ChatMessage

log = logging.getLogger(__name__)


SYSTEM_PROMPT = (
    "You are a helpful task-management assistant for a productivity app. "
    "You can discuss tasks, help plan work, and answer general questions. "
    "Be concise and actionable."
)


def _to_lc(messages: List[ChatMessage]):
    out = [SystemMessage(content=SYSTEM_PROMPT)]
    for m in messages:
        if m.role == "user":
            out.append(HumanMessage(content=m.content))
        elif m.role == "assistant":
            out.append(AIMessage(content=m.content))
        elif m.role == "system":
            out.append(SystemMessage(content=m.content))
    return out


async def run_chat(messages: List[ChatMessage]) -> tuple[str, dict]:
    t0 = time.monotonic()
    key = settings.openai_api_key
    # Treat obvious placeholder keys as unset so the template works out of the box.
    looks_placeholder = (not key) or ("xxxx" in key.lower()) or key.lower().startswith("sk-xxx")
    if looks_placeholder:
        last = next((m.content for m in reversed(messages) if m.role == "user"), "")
        log.info("run_chat offline-demo messages=%d", len(messages))
        return (
            f"[offline-demo] received: {last!r}. "
            "Set OPENAI_API_KEY to enable real LLM responses.",
            {"model": "offline-demo"},
        )

    log.info("run_chat llm=%s messages=%d", settings.model_name, len(messages))
    try:
        llm = ChatOpenAI(
            model=settings.model_name,
            api_key=key,
            temperature=0.3,
        )
        resp = await llm.ainvoke(_to_lc(messages))
        usage = getattr(resp, "usage_metadata", None) or {}
        elapsed_ms = int((time.monotonic() - t0) * 1000)
        log.info(
            "run_chat ok model=%s elapsedMs=%d usage=%s",
            settings.model_name, elapsed_ms, usage,
        )
        return resp.content, usage
    except Exception as ex:  # noqa: BLE001 - graceful template-level fallback
        log.warning("run_chat llm-failed fallback-to-offline err=%s", ex.__class__.__name__)
        last = next((m.content for m in reversed(messages) if m.role == "user"), "")
        return (
            f"[offline-demo/{ex.__class__.__name__}] received: {last!r}. "
            "LLM call failed; check OPENAI_API_KEY / network.",
            {"model": "offline-demo", "error": ex.__class__.__name__},
        )
