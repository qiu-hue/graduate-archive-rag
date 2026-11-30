import os
import unittest

from app.config import settings
from app.models import KnowledgeDocument, KnowledgeHit, RagSearchRequest
from app.retriever import SemanticRetriever, has_sufficient_evidence


def make_hit(vector_score: float, keyword_score: float, final_score: float) -> KnowledgeHit:
    document = KnowledgeDocument(
        id="test-document",
        title="测试片段",
        section="测试章节",
        roles=("ADMIN",),
        module="test",
        route="/dashboard",
        keywords=("测试",),
        content="这是一段长度足够的测试知识内容，用于验证检索证据阈值。",
        source_file="test.yml",
    )
    return KnowledgeHit(
        document=document,
        vector_score=vector_score,
        keyword_score=keyword_score,
        score=final_score,
    )


class EvidencePolicyTests(unittest.TestCase):
    def test_low_semantic_similarity_is_rejected_even_with_full_keyword_score(self):
        hit = make_hit(vector_score=0.28, keyword_score=1.0, final_score=0.42)

        self.assertFalse(has_sufficient_evidence(hit, settings))

    def test_low_final_score_is_rejected_even_when_semantic_score_passes(self):
        hit = make_hit(vector_score=0.46, keyword_score=0.0, final_score=0.30)

        self.assertFalse(has_sufficient_evidence(hit, settings))

    def test_strong_semantic_and_final_scores_are_accepted(self):
        hit = make_hit(vector_score=0.72, keyword_score=0.8, final_score=0.73)

        self.assertTrue(has_sufficient_evidence(hit, settings))


@unittest.skipUnless(
    os.getenv("RUN_RAG_INTEGRATION_TESTS") == "1",
    "set RUN_RAG_INTEGRATION_TESTS=1 to load the embedding model",
)
class RetrievalIntegrationTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.retriever = SemanticRetriever(settings)
        cls.retriever.initialize()

    def search(self, query: str, role: str):
        return self.retriever.search(
            RagSearchRequest(
                query=query,
                allowedRoles=[role, "ALL"],
                currentRoute="",
                topK=3,
            )
        )

    def test_role_filtered_domain_question_returns_expected_source(self):
        hits, insufficient = self.search("学生导入之后为什么查不到？", "ADMIN")

        self.assertFalse(insufficient)
        self.assertEqual("admin-student-not-found", hits[0].document.id)

    def test_unrelated_question_is_rejected(self):
        hits, insufficient = self.search("食堂几点开门？", "ADMIN")

        self.assertTrue(insufficient)
        self.assertEqual([], hits)

    def test_keyword_only_irrelevant_question_is_rejected(self):
        hits, insufficient = self.search("帮我写一首诗", "STUDENT")

        self.assertTrue(insufficient)
        self.assertEqual([], hits)

    def test_student_cannot_retrieve_admin_only_content(self):
        hits, insufficient = self.search("高校管理员怎么导入学生？", "STUDENT")

        if not insufficient:
            self.assertFalse(
                any(hit.document.id.startswith("admin-") for hit in hits)
            )


if __name__ == "__main__":
    unittest.main()
