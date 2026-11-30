import os
from dataclasses import dataclass
from pathlib import Path


SERVICE_DIR = Path(__file__).resolve().parents[1]
REPOSITORY_ROOT = SERVICE_DIR.parent


def _path_from_env(name: str, default: Path) -> Path:
    value = os.getenv(name)
    return Path(value).expanduser().resolve() if value else default


@dataclass(frozen=True)
class Settings:
    knowledge_dir: Path = _path_from_env(
        "KNOWLEDGE_DIR",
        REPOSITORY_ROOT / "backend" / "src" / "main" / "resources" / "knowledge",
    )
    index_dir: Path = _path_from_env("RAG_INDEX_DIR", SERVICE_DIR / "index")
    model_cache_dir: Path = _path_from_env(
        "RAG_MODEL_CACHE_DIR", SERVICE_DIR / ".model_cache"
    )
    embedding_model: str = os.getenv(
        "RAG_EMBEDDING_MODEL", "BAAI/bge-small-zh-v1.5"
    )
    query_prefix: str = os.getenv(
        "RAG_QUERY_PREFIX", "为这个句子生成表示以用于检索相关文章："
    )
    default_top_k: int = int(os.getenv("RAG_DEFAULT_TOP_K", "6"))
    candidate_k: int = int(os.getenv("RAG_CANDIDATE_K", "10"))
    vector_weight: float = float(os.getenv("RAG_VECTOR_WEIGHT", "0.8"))
    keyword_weight: float = float(os.getenv("RAG_KEYWORD_WEIGHT", "0.2"))
    route_boost: float = float(os.getenv("RAG_ROUTE_BOOST", "0.05"))
    min_vector_score: float = float(os.getenv("RAG_MIN_VECTOR_SCORE", "0.45"))
    min_final_score: float = float(os.getenv("RAG_MIN_FINAL_SCORE", "0.38"))


settings = Settings()
