from decimal import Decimal
from uuid import uuid4

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.database import get_db
from app.models import BankAccount, Transaction, User
from app.schemas import AccountCreate, AccountResponse

router = APIRouter(prefix="/accounts", tags=["Bank Accounts"])


@router.post("", response_model=AccountResponse, status_code=status.HTTP_201_CREATED)
def create_account(payload: AccountCreate, db: Session = Depends(get_db)):
    user = db.query(User).filter(User.id == payload.user_id).first()
    if not user:
        raise HTTPException(status_code=404, detail="User not found.")

    account_number = f"ACCT-{uuid4().hex[:10].upper()}"
    initial_amount = payload.initial_deposit.quantize(Decimal("0.01"))

    account = BankAccount(
        user_id=user.id,
        account_number=account_number,
        balance=initial_amount,
        status="ACTIVE",
    )
    db.add(account)
    db.flush()

    if initial_amount > Decimal("0.00"):
        tx = Transaction(
            account_id=account.id,
            tx_type="DEPOSIT",
            amount=initial_amount,
            reference_code=f"TX-{uuid4().hex[:10].upper()}",
            status="COMPLETED",
        )
        db.add(tx)

    db.commit()
    db.refresh(account)
    return account


@router.get("/{account_id}", response_model=AccountResponse)
def get_account(account_id: int, db: Session = Depends(get_db)):
    account = db.query(BankAccount).filter(BankAccount.id == account_id).first()
    if not account:
        raise HTTPException(status_code=404, detail="Account not found.")
    return account


@router.get("/user/{user_id}", response_model=list[AccountResponse])
def list_user_accounts(user_id: int, db: Session = Depends(get_db)):
    return db.query(BankAccount).filter(BankAccount.user_id == user_id).all()