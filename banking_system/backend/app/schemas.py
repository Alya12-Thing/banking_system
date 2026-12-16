from datetime import datetime
from decimal import Decimal
from typing import Literal

from pydantic import BaseModel, EmailStr, Field


# --- User & Didit KYC Schemas ---
class UserCreate(BaseModel):
    full_name: str = Field(..., min_length=2, max_length=120)
    email: EmailStr


class UserResponse(BaseModel):
    id: int
    full_name: str
    email: str
    kyc_status: str
    didit_session_id: str | None = None
    created_at: datetime

    model_config = {"from_attributes": True}


class DiditSessionRequest(BaseModel):
    user_id: int
    callback_url: str | None = None


class DiditSessionResponse(BaseModel):
    user_id: int
    session_id: str
    verification_url: str | None = None
    kyc_status: str


class KycStatusUpdate(BaseModel):
    user_id: int
    kyc_status: Literal["PENDING", "VERIFIED", "REJECTED"]
    didit_session_id: str | None = None


# --- Bank Account Schemas ---
class AccountCreate(BaseModel):
    user_id: int
    initial_deposit: Decimal = Field(default=Decimal("0.00"), ge=Decimal("0.00"))


class AccountResponse(BaseModel):
    id: int
    user_id: int
    account_number: str
    balance: Decimal
    status: str
    created_at: datetime

    model_config = {"from_attributes": True}


# --- Transaction & PayMongo Schemas ---
class PayMongoIntentRequest(BaseModel):
    account_id: int
    amount: Decimal = Field(..., gt=Decimal("0.00"))
    description: str = Field(default="Bank Online Transaction", max_length=150)
    tx_type: Literal["DEPOSIT", "TRANSFER", "PAYMENT"] = "DEPOSIT"


class TransactionResponse(BaseModel):
    id: int
    account_id: int
    tx_type: str
    amount: Decimal
    reference_code: str
    provider_ref: str | None = None
    status: str
    created_at: datetime

    model_config = {"from_attributes": True}