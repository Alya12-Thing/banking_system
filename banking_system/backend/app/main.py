from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app import models  # noqa: F401 - registers SQLAlchemy models with Base
from app.config import settings
from app.database import Base, engine
from app.routers import accounts, auth_kyc, transactions

Base.metadata.create_all(bind=engine)

app = FastAPI(title=settings.APP_NAME)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.get("/")
def health_check():
    return {
        "status": "ok",
        "app": settings.APP_NAME,
        "message": "Backend API is running.",
    }


app.include_router(auth_kyc.router)
app.include_router(accounts.router)
app.include_router(transactions.router)