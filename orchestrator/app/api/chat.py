import logging

from fastapi import APIRouter, Depends, Header, HTTPException, status

from ..agents.task_agent import run_chat
from ..config import settings
from ..logging_config import audit, user_id_var
from ..schemas import ChatRequest, ChatResponse

log = logging.getLogger(__name__)
router = APIRouter(prefix="/agent", tags=["agent"])


async def verify_api_key(x_api_key: str | None = Header(default=None)):
    if settings.orch_api_key and x_api_key != settings.orch_api_key:
        log.warning("api key rejected")
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="invalid api key")


@router.post("/chat", response_model=ChatResponse, dependencies=[Depends(verify_api_key)])
async def chat(req: ChatRequest) -> ChatResponse:
    uid = str(req.userId) if req.userId is not None else "-"
    user_id_var.set(uid)

    audit(
        "AGENT_CHAT_REQUEST",
        userId=uid,
        messageCount=len(req.messages),
        model=settings.model_name,
    )
    try:
        reply, usage = await run_chat(req.messages)
    except Exception as e:
        log.exception("run_chat failed userId=%s", uid)
        audit("AGENT_CHAT_FAILURE", userId=uid, error=type(e).__name__)
        raise HTTPException(status_code=500, detail=str(e))

    audit(
        "AGENT_CHAT_RESPONSE",
        userId=uid,
        model=settings.model_name,
        replyChars=len(reply or ""),
        usage=usage,
    )
    return ChatResponse(reply=reply, model=settings.model_name, usage=usage)
