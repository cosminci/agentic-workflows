import unittest

from scala_review import has_current_verdict, reviewed_head


class ScalaReviewTest(unittest.TestCase):
    head = "current"
    evidence = "CV-01: PASS\nDeclaration: RoutesTest.scala:243; caller: RoutesTest.scala:52; builds a request."

    def review(self, *, login="reviewer", commit_id=head, state="APPROVED", body=evidence):
        return {"user": {"login": login}, "commit_id": commit_id, "state": state, "body": body}

    def passes(self, *reviews):
        return has_current_verdict(reviews, author="implementer", reviewer="reviewer", head=self.head)

    def test_requires_independent_current_approval_with_evidence(self):
        self.assertTrue(self.passes(self.review()))
        for review in (
            self.review(login="IMPLEMENTER"),
            self.review(login="unselected"),
            self.review(commit_id="previous"),
            self.review(state="COMMENTED"),
            self.review(body="CV-01: PASS"),
            self.review(body="> CV-01: PASS\nQuoted review."),
        ):
            with self.subTest(review=review):
                self.assertFalse(self.passes(review))

    def test_accepts_not_applicable_with_reason(self):
        self.assertTrue(self.passes(self.review(body="CV-01: N/A\nOnly an import was deleted.")))

    def test_dismissed_or_replaced_approval_does_not_count(self):
        self.assertFalse(self.passes(self.review(), self.review(state="DISMISSED")))
        self.assertFalse(self.passes(self.review(), self.review(body="Approved.")))
        self.assertTrue(self.passes(self.review(), self.review(state="COMMENTED", body="Thanks.")))

    def test_unresolved_request_for_changes_blocks(self):
        changes = self.review(state="CHANGES_REQUESTED", commit_id="previous")
        self.assertFalse(self.passes(self.review(), changes, self.review(login="unselected")))
        self.assertTrue(self.passes(changes, self.review()))

    def test_selected_reviewer_cannot_be_author(self):
        approval = self.review(login="IMPLEMENTER")
        self.assertFalse(has_current_verdict(
            [approval], author="implementer", reviewer="implementer", head=self.head
        ))

    def test_refuses_a_moved_or_closed_pull_request(self):
        opened = {"state": "open", "head": {"sha": self.head}, "user": {"login": "implementer"}}
        for final in (opened, {**opened, "state": "closed"}, {**opened, "head": {"sha": "moved"}}):
            with self.subTest(final=final):
                responses = iter([opened, [[self.review()]], final])
                head = reviewed_head(lambda *args: next(responses), "owner/repo", 1, "reviewer")
                self.assertEqual(head, self.head if final == opened else None)
