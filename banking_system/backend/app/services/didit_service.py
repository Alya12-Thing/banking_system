from uuid import uuid4
import httpx

from app.config import settings


async def create_didit_verification_session(
    user_id: int,
    email: str,
    callback_url: str | None = None,
) -> dict:
    # Local fallback if DIDIT_API_KEY is not yet set in .env
    if not settings.DIDIT_API_KEY:
        session_id = f"didit_mock_{uuid4().hex[:10]}"
        return {
            "session_id": session_id,
            "verification_url": f"https://verification.didit.me/session/{session_id}?user_id={user_id}",
            "kyc_status": "PENDING",
            "mode": "mock",
        }

    headers = {
        "x-api-key": settings.DIDIT_API_KEY,
        "Content-Type": "application/json",
    }
    payload = {
        "vendor_data": str(user_id),
        "email": email,
    }
    if settings.DIDIT_WORKFLOW_ID:
        payload["workflow_id"] = settings.DIDIT_WORKFLOW_ID
    if callback_url:
        payload["callback"] = callback_url

    endpoint = f"{settings.DIDIT_BASE_URL.rstrip('/')}/v2/session/"
    async with httpx.AsyncClient(timeout=20.0) as client:
        response = await client.post(endpoint, headers=headers, json=payload)
        response.raise_for_status()
        data = response.json()

    return {
        "session_id": data.get("session_id") or data.get("id") or f"didit_{uuid4().hex[:10]}",
        "verification_url": data.get("url") or data.get("verification_url"),
        "kyc_status": "PENDING",
        "mode": "live",
    }