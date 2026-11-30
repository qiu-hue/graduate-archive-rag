import json
from datetime import datetime, timezone
from pathlib import Path

import numpy as np
from fastembed import TextEmbedding

from app.config import Settings
from app.knowledge import knowledge_hash, load_knowledge_documents
from app.models import KnowledgeDocument


DYNAMIC_DOCUMENTS_FILE = "dynamic_documents.json"


def normalize_rows(vectors: np.ndarray) -> np.ndarray:
    norms = np.linalg.norm(vectors, axis=1, keepdims=True)
    norms[norms == 0] = 1.0
    return vectors / norms


def embed_texts(
    settings: Settings,
    texts: list[str],
    model: TextEmbedding | None = None,
) -> np.ndarray:
    embedding_model = model or TextEmbedding(
        model_name=settings.embedding_model,
        cache_dir=str(settings.model_cache_dir),
    )
    vectors = np.asarray(
        list(embedding_model.embed(texts, batch_size=16)),
        dtype=np.float32,
    )
    return normalize_rows(vectors)


def load_dynamic_documents(settings: Settings) -> list[KnowledgeDocument]:
    path = settings.index_dir / DYNAMIC_DOCUMENTS_FILE
    if not path.exists():
        return []
    raw = json.loads(path.read_text(encoding="utf-8"))
    if not isinstance(raw, list):
        raise RuntimeError(f"{DYNAMIC_DOCUMENTS_FILE} 必须是数组")
    return [
        KnowledgeDocument.from_mapping(item, item.get("sourceFile", "PDF"))
        for item in raw
    ]


def saved_dynamic_documents(settings: Settings) -> list[KnowledgeDocument]:
    return load_dynamic_documents(settings)


def build_index(
    settings: Settings,
    dynamic_documents: list[KnowledgeDocument] | None = None,
) -> dict:
    static_documents = load_knowledge_documents(settings.knowledge_dir)
    dynamic = (
        load_dynamic_documents(settings)
        if dynamic_documents is None
        else dynamic_documents
    )
    documents = static_documents + dynamic
    settings.index_dir.mkdir(parents=True, exist_ok=True)

    vectors = embed_texts(
        settings,
        [document.embedding_text() for document in documents],
    )
    chunks_path = settings.index_dir / "chunks.json"
    vectors_path = settings.index_dir / "embeddings.npy"
    manifest_path = settings.index_dir / "manifest.json"

    chunks_path.write_text(
        json.dumps(
            [document.to_dict() for document in documents],
            ensure_ascii=False,
            indent=2,
        ),
        encoding="utf-8",
    )
    np.save(vectors_path, vectors)

    manifest = {
        "model": settings.embedding_model,
        "dimension": int(vectors.shape[1]),
        "knowledgeCount": len(documents),
        "staticCount": len(static_documents),
        "dynamicCount": len(dynamic),
        "knowledgeHash": knowledge_hash(documents),
        "builtAt": datetime.now(timezone.utc).isoformat(),
    }
    manifest_path.write_text(
        json.dumps(manifest, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )
    (settings.index_dir / DYNAMIC_DOCUMENTS_FILE).write_text(
        json.dumps(
            [document.to_dict() for document in dynamic],
            ensure_ascii=False,
            indent=2,
        ),
        encoding="utf-8",
    )
    return manifest
