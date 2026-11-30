import sys
from pathlib import Path


SERVICE_DIR = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(SERVICE_DIR))

from app.config import settings  # noqa: E402
from app.indexer import build_index  # noqa: E402


if __name__ == "__main__":
    manifest = build_index(settings)
    print(
        "Semantic index built: "
        f"knowledge={manifest['knowledgeCount']} "
        f"dimension={manifest['dimension']} "
        f"model={manifest['model']}"
    )
