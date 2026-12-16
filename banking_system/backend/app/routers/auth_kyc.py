from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.database import get_db
from app.models import User
from app.schemas import (
    DiditSessionRequest,
    DiditSessionResponse,
    KycStatusUpdate,
    UserCreate,
    UserResponse,
)
from app.services.didit_service import create_didit_verification_session

router = APIRouter(tags=["Users & Didit KYC"])


@router.post("/users", response_model=UserResponse, status_code=status.HTTP_201_CREATED)
def create_user(payload: UserCreate, db: Session = Depends(get_db)):
    existing = db.query(User).filter(User.email == payload.email).first()
    if existing:
        raise HTTPException(status_code=400, detail="Email is already registered.")

    user = User(full_name=payload.full_name, email=payload.email, kyc_status="PENDING")
    db.add(user)
    db.commit()
    db.refresh(user)
    return user


@router.post("/kyc/didit/session", response_model=DiditSessionResponse)
async def start_didit_session(payload: DiditSessionRequest, db: Session = Depends(get_db)):
    user = db.query(User).filter(User.id == payload.user_id).first()
    if not user:
        raise HTTPException(status_code=404, detail="User not found.")

    session_data = await create_didit_verification_session(
        user_id=user.id,
        email=user.email,
        callback_url=payload.callback_url,
    )
    user.didit_session_id = session_data["session_id"]
    user.kyc_status = session_data["kyc_status"]
    db.commit()
    db.refresh(user)

    return DiditSessionResponse(
        user_id=user.id,
        session_id=session_data["session_id"],
        verification_url=session_data.get("verification_url"),
        kyc_status=user.kyc_status,
    )


@router.post("/kyc/didit/status", response_model=UserResponse)
def update_kyc_status(payload: KycStatusUpdate, db: Session = Depends(get_db)):
    user = db.query(User).filter(User.id == payload.user_id).first()
    if not user:
        raise HTTPException(status_code=404, detail="User not found.")

    user.kyc_status = payload.kyc_status
    if payload.didit_session_id:
        user.didit_session_id = payload.didit_session_id

    db.commit()
    db.refresh(user)
    return user


@router.get("/users/{user_id}/kyc", response_model=UserResponse)
def get_user_kyc(user_id: int, db: Session = Depends(get_db)):
    user = db.query(User).filter(User.id == user_id).first()
    if not user:
        raise HTTPException(status_code=404, detail="User not found.")
    return user