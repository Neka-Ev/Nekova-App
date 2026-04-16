from pathlib import Path
import sys
import logging

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

# Allow both `python developer/app.py` and `python -m developer.app`.
CURRENT_DIR = Path(__file__).resolve().parent
PYTHON_BACKEND_ROOT = CURRENT_DIR.parent
if str(PYTHON_BACKEND_ROOT) not in sys.path:
    sys.path.insert(0, str(PYTHON_BACKEND_ROOT))

from developer.routes.knowledge import router as knowledge_router


app = FastAPI(title="Developer Knowledge Agent", version="0.1.0")
logger = logging.getLogger(__name__)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(knowledge_router, prefix="/developer/knowledge", tags=["developer-knowledge"])


@app.on_event("startup")
def preload_embedding_on_startup() -> None:
    """Warm up embedding/vector dependencies at boot to avoid first-request cold start."""
    try:
        from core.rag import rag_manager

        # Touch core properties so lazy backends initialize during startup.
        _ = rag_manager.embedding_function
        _ = rag_manager.vector_store
        _ = rag_manager.retriever
        logger.info("RAG warm-up finished on startup.")
    except Exception as exc:
        logger.exception("RAG warm-up failed on startup: %s", exc)


@app.get("/health")
def health() -> dict:
    return {"ok": True, "service": "developer-knowledge-agent"}


if __name__ == "__main__":
    import uvicorn

    uvicorn.run("developer.app:app", host="0.0.0.0", port=8001, reload=False)

