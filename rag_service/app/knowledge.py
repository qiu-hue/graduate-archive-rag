import hashlib
import re
from pathlib import Path

import yaml

from app.models import ALLOWED_ROLES, KnowledgeDocument


SENSITIVE_PATTERNS = (
    re.compile(r"jdbc:mysql", re.IGNORECASE),
    re.compile(r"DEEPSEEK_API_KEY", re.IGNORECASE),
    re.compile(r"\bsk-[A-Za-z0-9_-]{16,}\b"),
    re.compile(r"\beyJ[A-Za-z0-9_-]{20,}\.[A-Za-z0-9_-]{10,}\."),
    re.compile(r"\broot\s*:\s*root\b", re.IGNORECASE),
    re.compile(r"(?<!\d)\d{17}[\dXx](?!\d)"),
)


class KnowledgeValidationError(ValueError):
    pass


def load_knowledge_documents(knowledge_dir: Path) -> list[KnowledgeDocument]:
    if not knowledge_dir.exists():
        raise KnowledgeValidationError(f"知识库目录不存在: {knowledge_dir}")

    files = sorted(knowledge_dir.glob("*.yml")) + sorted(knowledge_dir.glob("*.yaml"))
    if not files:
        raise KnowledgeValidationError(f"知识库目录中没有 YAML 文件: {knowledge_dir}")

    documents: list[KnowledgeDocument] = []
    for file_path in files:
        with file_path.open("r", encoding="utf-8") as stream:
            payload = yaml.safe_load(stream)
        raw_documents = payload.get("documents", []) if isinstance(payload, dict) else []
        if not isinstance(raw_documents, list):
            raise KnowledgeValidationError(f"{file_path.name}: documents 必须是列表")
        for raw_document in raw_documents:
            if not isinstance(raw_document, dict):
                raise KnowledgeValidationError(f"{file_path.name}: 知识片段必须是对象")
            documents.append(
                KnowledgeDocument.from_mapping(raw_document, file_path.name)
            )

    validate_documents(documents)
    return documents


def validate_documents(documents: list[KnowledgeDocument]) -> None:
    seen_ids: set[str] = set()
    for document in documents:
        prefix = f"{document.source_file}/{document.id or '<missing-id>'}"
        if not document.id or not re.fullmatch(r"[a-z0-9][a-z0-9-]{2,80}", document.id):
            raise KnowledgeValidationError(f"{prefix}: id 必须是小写字母、数字和连字符")
        if document.id in seen_ids:
            raise KnowledgeValidationError(f"{prefix}: id 重复")
        seen_ids.add(document.id)

        if not document.title or not document.section or not document.content:
            raise KnowledgeValidationError(f"{prefix}: title、section、content 不能为空")
        if not document.roles:
            raise KnowledgeValidationError(f"{prefix}: roles 不能为空")
        invalid_roles = set(document.roles) - ALLOWED_ROLES
        if invalid_roles:
            raise KnowledgeValidationError(
                f"{prefix}: 非法角色 {', '.join(sorted(invalid_roles))}"
            )
        if document.route and not document.route.startswith("/"):
            raise KnowledgeValidationError(f"{prefix}: route 必须以 / 开头")
        if not 40 <= len(document.content) <= 1000:
            raise KnowledgeValidationError(f"{prefix}: content 长度必须在 40 到 1000 字之间")
        if any(pattern.search(document.content) for pattern in SENSITIVE_PATTERNS):
            raise KnowledgeValidationError(f"{prefix}: 检测到疑似敏感信息")


def knowledge_hash(documents: list[KnowledgeDocument]) -> str:
    digest = hashlib.sha256()
    for document in documents:
        digest.update(document.id.encode("utf-8"))
        digest.update(document.embedding_text().encode("utf-8"))
        digest.update("|".join(document.roles).encode("utf-8"))
        digest.update(document.effective_at.encode("utf-8"))
        digest.update(document.expires_at.encode("utf-8"))
        digest.update(b"1" if document.enabled else b"0")
    return digest.hexdigest()
