"""Synthetic NextApprove decision prototype; never performs or verifies an e-signature."""
from dataclasses import dataclass
from enum import Enum
import re
from hashlib import sha256
import secrets

_DIGEST = re.compile(r"[0-9a-f]{64}\Z")


class Method(str, Enum):
    INTERNAL_APPROVAL = "internal_approval"
    QUALIFIED_E_SIGNATURE = "qualified_e_signature"


class State(str, Enum):
    PENDING = "pending"
    INTERNAL_APPROVED = "internal_approved"
    SIGNATURE_PROVIDER_UNAVAILABLE = "signature_provider_unavailable"
    REJECTED = "rejected"
    STALE = "stale"


@dataclass(frozen=True)
class Decision:
    document_sha256: str
    scope: str
    authorized_actor: str
    method: Method
    state: State = State.PENDING


def new_synthetic_request(document_sha256, scope, authorized_actor, method):
    if not isinstance(document_sha256, str) or not _DIGEST.fullmatch(document_sha256):
        raise ValueError("Exact document SHA-256 is required")
    if not isinstance(scope, str) or not scope.strip():
        raise ValueError("Scope is required")
    if not isinstance(authorized_actor, str) or not authorized_actor.startswith("synthetic:"):
        raise ValueError("Only synthetic actors are permitted")
    if not authorized_actor.removeprefix("synthetic:").strip():
        raise ValueError("A synthetic actor ID is required")
    return Decision(document_sha256, scope, authorized_actor, Method(method))


def mark_revised(request, new_document_sha256):
    if not isinstance(new_document_sha256, str) or not _DIGEST.fullmatch(new_document_sha256):
        raise ValueError("Exact new document SHA-256 is required")
    if new_document_sha256 == request.document_sha256:
        return request
    return Decision(request.document_sha256, request.scope, request.authorized_actor,
                    request.method, State.STALE)


def record_synthetic_decision(request, *, actor, document_sha256, scope, choice):
    if request.state is not State.PENDING:
        raise ValueError("Only a pending request can be decided")
    if actor != request.authorized_actor or scope != request.scope:
        raise PermissionError("Decision is outside the actor's demo scope")
    if document_sha256 != request.document_sha256:
        raise ValueError("The reviewed document has changed")
    if choice not in {"approve", "reject"}:
        raise ValueError("An explicit decision is required")
    if choice == "reject":
        state = State.REJECTED
    elif request.method is Method.INTERNAL_APPROVAL:
        state = State.INTERNAL_APPROVED
    else:
        # A human click, a GitHub vote, a UI success message or a caller-supplied
        # receipt never proves a qualified signature. This pilot has no provider.
        state = State.SIGNATURE_PROVIDER_UNAVAILABLE
    return Decision(request.document_sha256, request.scope, request.authorized_actor,
                    request.method, state)


def can_continue_synthetic(request, document_sha256, scope, required_method):
    return (request.state is State.INTERNAL_APPROVED
            and request.method is Method.INTERNAL_APPROVAL
            and required_method is Method.INTERNAL_APPROVAL
            and request.document_sha256 == document_sha256
            and request.scope == scope)


@dataclass(frozen=True)
class SyntheticAnchor:
    commitment: str
    private_nonce: bytes
    status: str = "simulation_only"


def simulate_anchor(request, nonce=None):
    """Demonstrate a commitment only: no provider, blockchain or legal signature."""
    if not request.authorized_actor.startswith("synthetic:"):
        raise PermissionError("Only synthetic inputs are permitted")
    if not _DIGEST.fullmatch(request.document_sha256):
        raise ValueError("Invalid document digest")
    selected = secrets.token_bytes(32) if nonce is None else nonce
    if not isinstance(selected, bytes) or len(selected) != 32:
        raise ValueError("A 32-byte nonce is required")
    material = (b"NextApprove synthetic anchor v1\x00" + selected
                + bytes.fromhex(request.document_sha256))
    return SyntheticAnchor(sha256(material).hexdigest(), selected)
