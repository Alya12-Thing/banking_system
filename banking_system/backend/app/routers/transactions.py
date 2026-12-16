from decimal import Decimal
from uuid import uuid4

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.database import get_db
from app.models import BankAccount, Transaction
from app.schemas import PayMongoIntentRequest, TransactionResponse
from app.services.paymongo_service import create_paymongo_payment_intent

router = APIRouter(prefix="/transactions", tags=["Transactions & PayMongo"])


@router.post("/paymongo/intent", response_model=TransactionResponse, status_code=status.HTTP_201_CREATED)
async def create_transaction_intent(payload: PayMongoIntentRequest, db: Session = Depends(get_db)):
    account = db.query(BankAccount).filter(BankAccount.id == payload.account_id).first()
    if not account:
        raise HTTPException(status_code=404, detail="Account not found.")
    if account.status != "ACTIVE":
        raise HTTPException(status_code=400, detail="Account is not active.")

    amount = payload.amount.quantize(Decimal("0.01"))
    if payload.tx_type in ("TRANSFER", "PAYMENT") and account.balance < amount:
        raise HTTPException(status_code=400, detail="Insufficient balance.")

    reference_code = f"TX-{uuid4().hex[:10].upper()}"
    pm_result = await create_paymongo_payment_intent(
        amount=amount,
        description=payload.description,
        reference_code=reference_code,
    )

    tx = Transaction(
        account_id=account.id,
        tx_type=payload.tx_type,
        amount=amount,
        reference_code=reference_code,
        provider_ref=pm_result.get("provider_ref"),
        status="PENDING",
    )
    db.add(tx)
    db.commit()
    db.refresh(tx)
    return tx


@router.post("/{transaction_id}/complete", response_model=TransactionResponse)
def complete_transaction(transaction_id: int, db: Session = Depends(get_db)):
    tx = db.query(Transaction).filter(Transaction.id == transaction_id).first()
    if not tx:
        raise HTTPException(status_code=404, detail="Transaction not found.")
    if tx.status == "COMPLETED":
        return tx

    account = db.query(BankAccount).filter(BankAccount.id == tx.account_id).first()
    if not account:
        raise HTTPException(status_code=404, detail="Account not found.")

    if tx.tx_type == "DEPOSIT":
        account.balance = (Decimal(account.balance) + Decimal(tx.amount)).quantize(Decimal("0.01"))
    elif tx.tx_type in ("TRANSFER", "PAYMENT"):
        if Decimal(account.balance) < Decimal(tx.amount):
            tx.status = "FAILED"
            db.commit()
            raise HTTPException(status_code=400, detail="Insufficient balance.")
        account.balance = (Decimal(account.balance) - Decimal(tx.amount)).quantize(Decimal("0.01"))

    tx.status = "COMPLETED"
    db.commit()
    db.refresh(tx)
    return tx


@router.get("/account/{account_id}", response_model=list[TransactionResponse])
def list_account_transactions(account_id: int, db: Session = Depends(get_db)):
    return (
        db.query(Transaction)
        .filter(Transaction.account_id == account_id)
        .order_by(Transaction.created_at.desc())
        .all()
    )