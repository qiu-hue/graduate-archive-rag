import unittest
from datetime import datetime

from app.dynamic import (
    build_dynamic_documents,
    is_document_active,
    normalize_roles,
    split_pdf_text,
)
from app.knowledge import knowledge_hash
from app.models import DynamicKnowledgeInput, KnowledgeDocument


LONG_TEXT = (
    "毕业生档案管理实行分级审核制度。学生提交材料后，由辅导员完成初审，"
    "学院审核人员完成规范性审核，档案馆工作人员完成终审和归档。"
    "本办法用于说明各角色的办理职责和常见问题处理方式。"
)


def make_document(**overrides) -> KnowledgeDocument:
    values = {
        "id": "pdf-1-001",
        "title": "档案管理办法",
        "section": "PDF 文档第 1 部分",
        "roles": ("ALL",),
        "module": "knowledge",
        "route": "",
        "keywords": (),
        "content": LONG_TEXT,
        "source_file": "policy.pdf",
    }
    values.update(overrides)
    return KnowledgeDocument(**values)


class DynamicDocumentTests(unittest.TestCase):
    def test_disabled_document_is_inactive(self):
        document = make_document(enabled=False)

        self.assertFalse(is_document_active(document))

    def test_future_document_is_inactive(self):
        document = make_document(effective_at="2099-01-01T00:00:00")

        self.assertFalse(is_document_active(document))

    def test_expired_document_is_inactive(self):
        document = make_document(expires_at="2000-01-01T00:00:00")

        self.assertFalse(is_document_active(document))

    def test_document_inside_validity_window_is_active(self):
        document = make_document(
            effective_at="2000-01-01T00:00:00",
            expires_at="2099-01-01T00:00:00",
        )

        self.assertTrue(
            is_document_active(
                document,
                now=datetime(2026, 11, 6, 12, 0, 0),
            )
        )

    def test_all_role_collapses_other_roles(self):
        self.assertEqual(("ALL",), normalize_roles(["admin", "ALL", "student"]))

    def test_invalid_role_is_rejected(self):
        with self.assertRaisesRegex(ValueError, "非法角色"):
            normalize_roles(["TEACHER"])

    def test_pdf_text_is_split_into_bounded_chunks(self):
        text = (LONG_TEXT + "\n") * 40

        chunks = split_pdf_text(text, max_length=300)

        self.assertGreater(len(chunks), 1)
        self.assertTrue(all(40 <= len(chunk) <= 300 for chunk in chunks))

    def test_rebuild_input_produces_chunked_pdf_documents(self):
        inputs = [
            DynamicKnowledgeInput(
                id=7,
                title="毕业生档案管理办法",
                fileName="policy.pdf",
                roles=["STUDENT", "COUNSELOR"],
                content=(LONG_TEXT + "\n") * 30,
                effectiveAt="2026-01-01 00:00:00",
                expiresAt="2027-01-01 00:00:00",
            )
        ]

        documents = build_dynamic_documents(inputs)

        self.assertGreater(len(documents), 1)
        self.assertEqual(("COUNSELOR", "STUDENT"), documents[0].roles)
        self.assertEqual("2026-01-01T00:00:00", documents[0].effective_at)
        self.assertEqual("2027-01-01T00:00:00", documents[0].expires_at)
        self.assertEqual("pdf-7-001", documents[0].id)

    def test_hash_changes_when_validity_changes(self):
        first = make_document()
        second = make_document(expires_at="2027-01-01T00:00:00")

        self.assertNotEqual(knowledge_hash([first]), knowledge_hash([second]))


if __name__ == "__main__":
    unittest.main()
