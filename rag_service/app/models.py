from dataclasses import dataclass
from typing import Any

from pydantic import BaseModel, Field


ALLOWED_ROLES = {
    "ALL",
    "ADMIN",
    "COUNSELOR",
    "REVIEWER",
    "ARCHIVIST",
    "STUDENT",
}


@dataclass(frozen=True)
class KnowledgeDocument:
    id: str
    title: str
    section: str
    roles: tuple[str, ...]
    module: str
    route: str
    keywords: tuple[str, ...]
    content: str
    source_file: str
    effective_at: str = ""
    expires_at: str = ""
    enabled: bool = True

    @classmethod
    def from_mapping(cls, value: dict[str, Any], source_file: str) -> "KnowledgeDocument":
        return cls(
            id=str(value.get("id", "")).strip(),
            title=str(value.get("title", "")).strip(),
            section=str(value.get("section", "")).strip(),
            roles=tuple(str(role).strip().upper() for role in value.get("roles", [])),
            module=str(value.get("module", "")).strip(),
            route=str(value.get("route", "")).strip(),
            keywords=tuple(str(keyword).strip() for keyword in value.get("keywords", [])),
            content=" ".join(str(value.get("content", "")).split()),
            source_file=source_file,
            effective_at=str(value.get("effectiveAt", "") or "").strip(),
            expires_at=str(value.get("expiresAt", "") or "").strip(),
            enabled=bool(value.get("enabled", True)),
        )

    def embedding_text(self) -> str:
        return "\n".join(
            [
                f"标题：{self.title}",
                f"章节：{self.section}",
                f"关键词：{'、'.join(self.keywords)}",
                f"正文：{self.content}",
            ]
        )

    def to_dict(self) -> dict[str, Any]:
        return {
            "id": self.id,
            "title": self.title,
            "section": self.section,
            "roles": list(self.roles),
            "module": self.module,
            "route": self.route,
            "keywords": list(self.keywords),
            "content": self.content,
            "sourceFile": self.source_file,
            "effectiveAt": self.effective_at,
            "expiresAt": self.expires_at,
            "enabled": self.enabled,
        }


@dataclass(frozen=True)
class KnowledgeHit:
    document: KnowledgeDocument
    vector_score: float
    keyword_score: float
    score: float

    def to_dict(self) -> dict[str, Any]:
        return {
            "id": self.document.id,
            "title": self.document.title,
            "section": self.document.section,
            "module": self.document.module,
            "route": self.document.route,
            "content": self.document.content,
            "vectorScore": round(self.vector_score, 6),
            "keywordScore": round(self.keyword_score, 6),
            "score": round(self.score, 6),
        }


class RagSearchRequest(BaseModel):
    query: str = Field(min_length=1, max_length=500)
    allowedRoles: list[str] = Field(min_length=1, max_length=6)
    currentRoute: str | None = Field(default=None, max_length=200)
    topK: int = Field(default=6, ge=1, le=10)


class RagSearchResponse(BaseModel):
    hits: list[dict[str, Any]]
    insufficientEvidence: bool
    knowledgeCount: int


class DynamicKnowledgeInput(BaseModel):
    id: int = Field(ge=1)
    title: str = Field(min_length=1, max_length=200)
    fileName: str = Field(min_length=1, max_length=255)
    roles: list[str] = Field(min_length=1, max_length=6)
    content: str = Field(min_length=40, max_length=300_000)
    effectiveAt: str | None = Field(default=None, max_length=40)
    expiresAt: str | None = Field(default=None, max_length=40)


class RagRebuildRequest(BaseModel):
    documents: list[DynamicKnowledgeInput] = Field(default_factory=list, max_length=200)


class RagRebuildResponse(BaseModel):
    ready: bool
    knowledgeCount: int
    dynamicChunkCount: int
    dimension: int
    knowledgeHash: str | None = None
