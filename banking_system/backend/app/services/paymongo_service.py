from decimal import Decimal, ROUND_HALF_UP
from uuid import uuid4
import httpx

from app.config import settings


def _to_centavos(amount: Decimal) -> int:
    quantized = amount.quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)
    return int(quantized * 100)


async def create_paymongo_payment_intent(
    amount: Decimal,
    description: str,
    reference_code: str,
) -> dict:
    # Local fallback if PAYMONGO_SECRET_KEY is not yet set in .env
    if not settings.PAYMONGO_SECRET_KEY:
        intent_id = f"pi_mock_{uuid4().hex[:12]}"
        return {
            "provider_ref": intent_id,
            "checkout_url": f"https://checkout.paymongo.com/mock/{intent_id}?ref={reference_code}",
            "status": "PENDING",
            "mode": "mock",
        }

    amount_in_centavos = _to_centavos(amount)
    payload = {
        "data": {
            "attributes": {
                "amount": amount_in_centavos,
                "currency": "PHP",
                "description": f"{description} ({reference_code})",
                "payment_method_allowed": ["card", "gcash", "paymaya"],
                "capture_type": "automatic",
            }
        }
    }

    async with httpx.AsyncClient(timeout=20.0) as client:
        response = await client.post(
            "https://api.paymongo.com/v1/payment_intents",
            auth=(settings.PAYMONGO_SECRET_KEY, ""),
            json=payload,
        )
        response.raise_for_status()
        body = response.json()

    data = body.get("data", {})
    attributes = data.get("attributes", {})
    return {
        "provider_ref": data.get("id"),
        "client_key": attributes.get("client_key"),
        "status": "PENDING",
        "mode": "live",
    }