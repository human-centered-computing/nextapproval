import unittest

from nextapprove_pilot import (Method, State, can_continue_synthetic, mark_revised,
                               new_synthetic_request, record_synthetic_decision, simulate_anchor)

A, B = "a" * 64, "b" * 64
ACTOR, SCOPE = "synthetic:reviewer-1", "approve-demo-document"


class ApprovalFlow(unittest.TestCase):
    def request(self, method=Method.INTERNAL_APPROVAL):
        return new_synthetic_request(A, SCOPE, ACTOR, method)

    def decide(self, request=None, **kwargs):
        args = dict(actor=ACTOR, document_sha256=A, scope=SCOPE, choice="approve")
        args.update(kwargs)
        return record_synthetic_decision(request or self.request(), **args)

    def test_internal_approval_only_permits_same_scope_and_revision(self):
        approved = self.decide()
        self.assertEqual(approved.state, State.INTERNAL_APPROVED)
        self.assertTrue(can_continue_synthetic(approved, A, SCOPE, Method.INTERNAL_APPROVAL))
        self.assertFalse(can_continue_synthetic(approved, B, SCOPE, Method.INTERNAL_APPROVAL))
        self.assertFalse(can_continue_synthetic(approved, A, "different", Method.INTERNAL_APPROVAL))

    def test_internal_approval_cannot_satisfy_e_signature(self):
        self.assertFalse(can_continue_synthetic(self.decide(), A, SCOPE, Method.QUALIFIED_E_SIGNATURE))

    def test_missing_provider_blocks_qualified_signature(self):
        result = self.decide(self.request(Method.QUALIFIED_E_SIGNATURE))
        self.assertEqual(result.state, State.SIGNATURE_PROVIDER_UNAVAILABLE)
        self.assertFalse(can_continue_synthetic(result, A, SCOPE, Method.QUALIFIED_E_SIGNATURE))

    def test_unauthorized_actor_rejected(self):
        with self.assertRaises(PermissionError):
            self.decide(actor="synthetic:other")

    def test_other_scope_rejected(self):
        with self.assertRaises(PermissionError):
            self.decide(scope="unrelated")

    def test_changed_document_requires_fresh_decision(self):
        with self.assertRaises(ValueError):
            self.decide(document_sha256=B)
        stale = mark_revised(self.decide(), B)
        self.assertEqual(stale.state, State.STALE)
        self.assertFalse(can_continue_synthetic(stale, A, SCOPE, Method.INTERNAL_APPROVAL))

    def test_rejected_request_never_proceeds(self):
        no = self.decide(choice="reject")
        self.assertEqual(no.state, State.REJECTED)
        self.assertFalse(can_continue_synthetic(no, A, SCOPE, Method.INTERNAL_APPROVAL))

    def test_no_vote_or_unknown_action_rejected(self):
        with self.assertRaises(ValueError):
            self.decide(choice="")

    def test_non_synthetic_actor_rejected(self):
        with self.assertRaises(ValueError):
            new_synthetic_request(A, SCOPE, "person", Method.QUALIFIED_E_SIGNATURE)

    def test_already_decided_request_rejected(self):
        with self.assertRaises(ValueError):
            self.decide(self.decide())


    def test_synthetic_anchor_does_not_approve_or_sign(self):
        request = self.request(Method.QUALIFIED_E_SIGNATURE)
        anchor = simulate_anchor(request, b"a" * 32)
        self.assertEqual(anchor.status, "simulation_only")
        self.assertFalse(can_continue_synthetic(request, A, SCOPE, Method.QUALIFIED_E_SIGNATURE))
        self.assertNotEqual(anchor.commitment, A)
        self.assertFalse(hasattr(anchor, "transaction_id"))

    def test_different_nonces_produce_different_commitments(self):
        request = self.request()
        self.assertNotEqual(simulate_anchor(request, b"a" * 32).commitment,
                            simulate_anchor(request, b"b" * 32).commitment)

    def test_changed_document_cannot_open_same_commitment(self):
        other = new_synthetic_request(B, SCOPE, ACTOR, Method.INTERNAL_APPROVAL)
        self.assertNotEqual(simulate_anchor(self.request(), b"a" * 32).commitment,
                            simulate_anchor(other, b"a" * 32).commitment)

    def test_unknown_future_signature_mode_never_downgrades(self):
        with self.assertRaises(ValueError):
            new_synthetic_request(A, SCOPE, ACTOR, "post_quantum_signature")
