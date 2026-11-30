import re
from datetime import datetime, timedelta, timezone

from app.models import ALLOWED_ROLES, DynamicKnowledgeInput, KnowledgeDocument


CHINA_TIMEZONE = timezone(timedelta(hours=8))
TIME_FORMAT = "%Y-%m-%dT%H:%M:%S"
MAX_CHUNK_LENGTH = 900
MIN_CHUNK_LENGTH = 40


def _parse_time(value: str) -> datetime | None:
    if not value or not value.strip():
        return None
    normalized = value.strip().replace("Z", "+00:00")
    parsed = datetime.fromisoformat(normalized)
    if parsed.tzinfo is not None:
        parsed = parsed.astimezone(CHINA_TIMEZONE).replace(tzinfo=None)
    return parsed


def is_document_active(
    document: KnowledgeDocument,
    now: datetime | None = None,
) -> bool:
    if not document.enabled:
        return False
    current = now or datetime.now(CHINA_TIMEZONE).replace(tzinfo=None)
    effective_at = _parse_time(document.effective_at)
    expires_at = _parse_time(document.expires_at)
    if effective_at is not None and current < effective_at:
        return False
    if expires_at is not None and current >= expires_at:
        return False
    return True


def normalize_time(value: str | None) -> str:
    parsed = _parse_time(value or "")
    return parsed.strftime(TIME_FORMAT) if parsed else ""


def normalize_roles(roles: list[str]) -> tuple[str, ...]:
    normalized = {
        role.strip().upper()
        for role in roles
        if role and role.strip()
    }
    invalid = normalized - ALLOWED_ROLES
    if invalid:
        raise ValueError(f"非法角色: {', '.join(sorted(invalid))}")
    if "ALL" in normalized:
        return ("ALL",)
    if not normalized:
        raise ValueError("文档适用范围不能为空")
    return tuple(sorted(normalized))


def split_pdf_text(text: str, max_length: int = MAX_CHUNK_LENGTH) -> list[str]:
    normalized = re.sub(r"[ \t]+", " ", text)
    normalized = re.sub(r"\n{2,}", "\n", normalized).strip()
    if not normalized:
        return []
    if len(normalized) <= max_length:
        return [normalized] if len(normalized) >= MIN_CHUNK_LENGTH else []

    sentences = re.findall(r".+?(?:[。！？!?；;]|(?=\n)|$)", normalized, re.S)
    chunks: list[str] = []
    current = ""
    for raw_sentence in sentences:
        sentence = raw_sentence.strip()
        if not sentence:
            continue
        if len(sentence) > max_length:
            if current:
                chunks.append(current)
                current = ""
            chunks.extend(
                sentence[index:index + max_length]
                for index in range(0, len(sentence), max_length)
            )
            continue
        if current and len(current) + len(sentence) > max_length:
            chunks.append(current)
            current = sentence
        else:
            current += sentence
    if current:
        chunks.append(current)

    if len(chunks) > 1 and len(chunks[-1]) < MIN_CHUNK_LENGTH:
        chunks[-2] = (chunks[-2] + chunks[-1])[-max_length:]
        chunks.pop()
    return [chunk for chunk in chunks if len(chunk) >= MIN_CHUNK_LENGTH]


def build_dynamic_documents(
    inputs: list[DynamicKnowledgeInput],
) -> list[KnowledgeDocument]:
    documents: list[KnowledgeDocument] = []
    for item in inputs:
        chunks = split_pdf_text(item.content)
        if not chunks:
            raise ValueError(f"{item.fileName}: 没有提取到有效文字")
        roles = normalize_roles(item.roles)
        effective_at = normalize_time(item.effectiveAt)
        expires_at = normalize_time(item.expiresAt)
        if effective_at and expires_at and effective_at >= expires_at:
            raise ValueError(f"{item.fileName}: 生效时间必须早于失效时间")
        for index, chunk in enumerate(chunks, start=1):
            documents.append(
                KnowledgeDocument(
                    id=f"pdf-{item.id}-{index:03d}",
                    title=item.title.strip(),
                    section=f"PDF 文档第 {index} 部分",
                    roles=roles,
                    module="knowledge",
                    route="",
                    keywords=(),
                    content=chunk,
                    source_file=item.fileName.strip(),
                    effective_at=effective_at,
                    expires_at=expires_at,
                    enabled=True,
                )
            )
    return documents
