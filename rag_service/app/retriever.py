import json
import logging
import re
import threading
from pathlib import Path

import jieba
import numpy as np
from fastembed import TextEmbedding
from rank_bm25 import BM25Okapi

from app.config import Settings
from app.dynamic import is_document_active
from app.indexer import build_index, embed_texts, load_dynamic_documents
from app.knowledge import knowledge_hash, load_knowledge_documents
from app.models import KnowledgeDocument, KnowledgeHit, RagSearchRequest


logger = logging.getLogger(__name__)
TOKEN_PATTERN = re.compile(r"[\u4e00-\u9fff]+|[A-Za-z0-9_]+")
STOPWORDS = {
    "的",
    "了",
    "吗",
    "呢",
    "怎么",
    "怎样",
    "为什么",
    "什么",
    "如何",
    "可以",
    "是否",
    "一下",
    "这个",
    "那个",
}


def tokenize(text: str) -> list[str]:
    tokens: list[str] = []
    for segment in TOKEN_PATTERN.findall(text.lower()):
        if re.fullmatch(r"[a-z0-9_]+", segment):
            tokens.append(segment)
            continue
        tokens.extend(
            token.strip()
            for token in jieba.lcut(segment)
            if token.strip() and token.strip() not in STOPWORDS
        )
    return tokens


def has_sufficient_evidence(
    best: KnowledgeHit | None,
    settings: Settings,
) -> bool:
    if best is None:
        return False
    return (
        best.vector_score >= settings.min_vector_score
        and best.score >= settings.min_final_score
    )


class SemanticRetriever:
    def __init__(self, settings: Settings):
        self.settings = settings
        self.documents: list[KnowledgeDocument] = []
        self.vectors = np.empty((0, 0), dtype=np.float32)
        self.bm25: BM25Okapi | None = None
        self.model: TextEmbedding | None = None
        self.manifest: dict = {}
        self.lock = threading.RLock()

    def initialize(self) -> None:
        self.settings.index_dir.mkdir(parents=True, exist_ok=True)
        self._load_or_build_index()
        self.model = TextEmbedding(
            model_name=self.settings.embedding_model,
            cache_dir=str(self.settings.model_cache_dir),
        )
        self._rebuild_bm25()
        logger.info(
            "语义索引已加载: knowledge=%s dimension=%s model=%s",
            len(self.documents),
            self.vectors.shape[1],
            self.settings.embedding_model,
        )

    def _load_or_build_index(self) -> None:
        chunks_path = self.settings.index_dir / "chunks.json"
        vectors_path = self.settings.index_dir / "embeddings.npy"
        manifest_path = self.settings.index_dir / "manifest.json"
        current_documents = (
            load_knowledge_documents(self.settings.knowledge_dir)
            + load_dynamic_documents(self.settings)
        )
        current_hash = knowledge_hash(current_documents)

        needs_build = not all(
            path.exists()
            for path in (chunks_path, vectors_path, manifest_path)
        )
        if not needs_build:
            manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
            needs_build = (
                manifest.get("model") != self.settings.embedding_model
                or manifest.get("knowledgeHash") != current_hash
            )

        if needs_build:
            logger.info("语义索引缺失或已过期，开始重建")
            build_index(self.settings)

        self.documents = [
            KnowledgeDocument.from_mapping(item, item.get("sourceFile", "index"))
            for item in json.loads(chunks_path.read_text(encoding="utf-8"))
        ]
        self.vectors = np.load(vectors_path).astype(np.float32)
        self.manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
        if len(self.documents) != self.vectors.shape[0]:
            raise RuntimeError("语义索引损坏: 片段数与向量数不一致")

    def rebuild(self, dynamic_documents: list[KnowledgeDocument]) -> dict:
        with self.lock:
            manifest = build_index(self.settings, dynamic_documents)
            self.documents = [
                KnowledgeDocument.from_mapping(item, item.get("sourceFile", "index"))
                for item in json.loads(
                    (self.settings.index_dir / "chunks.json").read_text(encoding="utf-8")
                )
            ]
            self.vectors = np.load(
                self.settings.index_dir / "embeddings.npy"
            ).astype(np.float32)
            self.manifest = manifest
            self._rebuild_bm25()
            return manifest

    def _rebuild_bm25(self) -> None:
        tokens = [tokenize(document.embedding_text()) for document in self.documents]
        self.bm25 = BM25Okapi(tokens)

    def search(
        self, request: RagSearchRequest
    ) -> tuple[list[KnowledgeHit], bool]:
        with self.lock:
            if self.model is None or self.bm25 is None:
                raise RuntimeError("语义检索服务尚未初始化")

            allowed_roles = {role.strip().upper() for role in request.allowedRoles}
            candidates = [
                index
                for index, document in enumerate(self.documents)
                if allowed_roles.intersection(document.roles)
                and is_document_active(document)
            ]
            if not candidates:
                return [], True

            query_text = f"{self.settings.query_prefix}{request.query.strip()}"
            query_vector = embed_texts(
                self.settings,
                [query_text],
                model=self.model,
            )[0]
            vector_scores = self.vectors @ query_vector

            keyword_scores = np.asarray(self.bm25.get_scores(tokenize(request.query)))
            keyword_max = float(np.max(keyword_scores)) if keyword_scores.size else 0.0
            if keyword_max > 0:
                keyword_scores = keyword_scores / keyword_max

            ranked: list[KnowledgeHit] = []
            for index in candidates:
                document = self.documents[index]
                vector_score = float(vector_scores[index])
                keyword_score = float(keyword_scores[index])
                score = (
                    self.settings.vector_weight * vector_score
                    + self.settings.keyword_weight * keyword_score
                )
                if request.currentRoute and request.currentRoute == document.route:
                    score += self.settings.route_boost
                ranked.append(
                    KnowledgeHit(
                        document=document,
                        vector_score=vector_score,
                        keyword_score=keyword_score,
                        score=score,
                    )
                )

            ranked.sort(key=lambda hit: hit.score, reverse=True)
            top_k = request.topK or self.settings.default_top_k
            hits = ranked[: max(top_k, self.settings.candidate_k)][:top_k]
            best = ranked[0] if ranked else None
            insufficient = not has_sufficient_evidence(best, self.settings)
            return hits if not insufficient else [], insufficient

    def health(self) -> dict:
        return {
            "ready": self.model is not None,
            "knowledgeCount": len(self.documents),
            "dynamicCount": sum(
                1
                for document in self.documents
                if not document.source_file.endswith((".yml", ".yaml"))
            ),
            "dimension": int(self.vectors.shape[1]) if self.vectors.size else 0,
            "model": self.settings.embedding_model,
            "knowledgeHash": self.manifest.get("knowledgeHash"),
        }
