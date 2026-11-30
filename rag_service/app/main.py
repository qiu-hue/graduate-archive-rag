import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI, HTTPException

from app.config import settings
from app.dynamic import build_dynamic_documents
from app.models import (
    RagRebuildRequest,
    RagRebuildResponse,
    RagSearchRequest,
    RagSearchResponse,
)
from app.retriever import SemanticRetriever


logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s %(levelname)s %(name)s - %(message)s",
)
logger = logging.getLogger(__name__)
retriever = SemanticRetriever(settings)


@asynccontextmanager
async def lifespan(_: FastAPI):
    try:
        retriever.initialize()
    except Exception:
        logger.exception("语义检索服务初始化失败")
        raise
    yield


app = FastAPI(
    title="Graduate Archive Semantic Retrieval",
    version="1.0.0",
    lifespan=lifespan,
)


@app.get("/internal/rag/health")
def health() -> dict:
    return retriever.health()


@app.post("/internal/rag/search", response_model=RagSearchResponse)
def search(request: RagSearchRequest) -> RagSearchResponse:
    try:
        hits, insufficient = retriever.search(request)
        return RagSearchResponse(
            hits=[hit.to_dict() for hit in hits],
            insufficientEvidence=insufficient,
            knowledgeCount=len(retriever.documents),
        )
    except RuntimeError as error:
        raise HTTPException(status_code=503, detail=str(error)) from error


@app.post("/internal/rag/rebuild", response_model=RagRebuildResponse)
def rebuild(request: RagRebuildRequest) -> RagRebuildResponse:
    try:
        dynamic_documents = build_dynamic_documents(request.documents)
        manifest = retriever.rebuild(dynamic_documents)
        return RagRebuildResponse(
            ready=True,
            knowledgeCount=manifest.get("knowledgeCount", 0),
            dynamicChunkCount=manifest.get("dynamicCount", 0),
            dimension=manifest.get("dimension", 0),
            knowledgeHash=manifest.get("knowledgeHash"),
        )
    except ValueError as error:
        raise HTTPException(status_code=400, detail=str(error)) from error
    except Exception as error:
        logger.exception("语义索引重建失败")
        raise HTTPException(status_code=503, detail="语义索引重建失败") from error


@app.get("/")
def root() -> dict:
    return {"service": "graduate-archive-rag", "health": "/internal/rag/health"}
