import tempfile
import unittest
from pathlib import Path

from app.knowledge import (
    KnowledgeValidationError,
    load_knowledge_documents,
    validate_documents,
)
from app.models import KnowledgeDocument


REPOSITORY_ROOT = Path(__file__).resolve().parents[2]
KNOWLEDGE_DIR = REPOSITORY_ROOT / "backend" / "src" / "main" / "resources" / "knowledge"
LONG_CONTENT = (
    "这是一段长度足够的测试知识内容，用于验证知识库格式和脱敏规则是否正确。"
    "测试片段只包含脱敏后的系统操作说明，不包含账号、密码或其他真实学生信息。"
)


def make_document(**overrides) -> KnowledgeDocument:
    values = {
        "id": "test-document",
        "title": "测试片段",
        "section": "测试章节",
        "roles": ("STUDENT",),
        "module": "test",
        "route": "/dashboard",
        "keywords": ("测试",),
        "content": LONG_CONTENT,
        "source_file": "test.yml",
    }
    values.update(overrides)
    return KnowledgeDocument(**values)


class KnowledgeValidationTests(unittest.TestCase):
    def test_repository_knowledge_is_valid(self):
        documents = load_knowledge_documents(KNOWLEDGE_DIR)

        self.assertEqual(24, len(documents))
        self.assertTrue(all(document.roles for document in documents))
        self.assertTrue(all(document.content.strip() for document in documents))

    def test_sensitive_database_credentials_are_rejected(self):
        document = make_document(
            content="这是一段长度足够的测试知识内容，但是错误地包含了 root:root 数据库密码。"
        )

        with self.assertRaisesRegex(KnowledgeValidationError, "疑似敏感信息"):
            validate_documents([document])

    def test_duplicate_ids_are_rejected(self):
        first = make_document()
        second = make_document(
            title="另一个片段",
            section="另一个章节",
            content=LONG_CONTENT + "该片段用于验证重复编号会被正确拒绝。",
        )

        with self.assertRaisesRegex(KnowledgeValidationError, "id 重复"):
            validate_documents([first, second])

    def test_invalid_role_is_rejected(self):
        document = make_document(roles=("TEACHER",))

        with self.assertRaisesRegex(KnowledgeValidationError, "非法角色"):
            validate_documents([document])

    def test_yaml_loader_rejects_unknown_role(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "invalid.yml"
            path.write_text(
                """
documents:
  - id: invalid-role
    title: 非法角色
    section: 测试
    roles: [TEACHER]
    module: test
    route: /dashboard
    keywords: [测试]
    content: 这是一段长度足够的测试知识内容，用于验证未知角色不会进入正式知识库。
""".strip(),
                encoding="utf-8",
            )

            with self.assertRaisesRegex(KnowledgeValidationError, "非法角色"):
                load_knowledge_documents(Path(directory))


if __name__ == "__main__":
    unittest.main()
