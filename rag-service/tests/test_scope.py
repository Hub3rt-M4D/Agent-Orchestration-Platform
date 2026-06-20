"""Tests for the Phase 1 scope model and header parsing.

Pure-Python tests — no DB, no network. Exercises:
  - Classification ordering / parsing
  - DocumentScope / ViewerScope construction + validation
  - allowed_classifications() for varying max levels
  - get_viewer_scope header dependency (happy path + every failure mode)
  - DocumentScopeModel API validation
"""

from __future__ import annotations

import pytest
from fastapi import HTTPException

from rag_service.api.scope import get_viewer_scope
from rag_service.domain.models import DocumentScopeModel
from rag_service.storage.base import Classification, DocumentScope, ViewerScope

# ── Classification ─────────────────────────────────────────────────────


def test_classification_order():
    assert Classification.public < Classification.internal
    assert Classification.internal < Classification.confidential
    assert Classification.confidential < Classification.restricted


def test_classification_parse_case_insensitive():
    assert Classification.parse("PUBLIC") is Classification.public
    assert Classification.parse("Internal") is Classification.internal


def test_classification_parse_rejects_unknown():
    with pytest.raises(ValueError, match="Unknown classification"):
        Classification.parse("top-secret")


# ── DocumentScope ──────────────────────────────────────────────────────


def test_document_scope_defaults_to_all_internal():
    s = DocumentScope()
    assert s.office == "all"
    assert s.department == "all"
    assert s.classification == "internal"
    assert s.groups == ()


def test_document_scope_rejects_invalid_classification():
    with pytest.raises(ValueError, match="Unknown classification"):
        DocumentScope(classification="confidentialish")


# ── ViewerScope ────────────────────────────────────────────────────────


def test_viewer_scope_allowed_classifications_internal():
    v = ViewerScope(office="o", department="d", max_classification="internal")
    assert v.allowed_classifications() == ("public", "internal")


def test_viewer_scope_allowed_classifications_confidential():
    v = ViewerScope(office="o", department="d", max_classification="confidential")
    assert v.allowed_classifications() == ("public", "internal", "confidential")


def test_viewer_scope_allowed_classifications_restricted_sees_all():
    v = ViewerScope(office="o", department="d", max_classification="restricted")
    assert v.allowed_classifications() == (
        "public",
        "internal",
        "confidential",
        "restricted",
    )


def test_viewer_scope_allowed_classifications_public_sees_only_public():
    v = ViewerScope(office="o", department="d", max_classification="public")
    assert v.allowed_classifications() == ("public",)


def test_viewer_scope_rejects_invalid_classification():
    with pytest.raises(ValueError, match="Unknown classification"):
        ViewerScope(office="o", department="d", max_classification="top-secret")


# ── get_viewer_scope dependency ────────────────────────────────────────


async def test_get_viewer_scope_happy_path():
    v = await get_viewer_scope(
        x_user_office="monterrey-hq",
        x_user_department="credit",
        x_user_max_classification="confidential",
        x_user_groups="fraud-team, credit-leadership",
    )
    assert v.office == "monterrey-hq"
    assert v.department == "credit"
    assert v.max_classification == "confidential"
    assert v.groups == ("fraud-team", "credit-leadership")


async def test_get_viewer_scope_missing_office_raises_422():
    with pytest.raises(HTTPException) as exc_info:
        await get_viewer_scope(
            x_user_office=None,
            x_user_department="credit",
            x_user_max_classification="internal",
        )
    assert exc_info.value.status_code == 422
    assert "X-User-Office" in exc_info.value.detail


async def test_get_viewer_scope_missing_max_classification_raises_422():
    with pytest.raises(HTTPException) as exc_info:
        await get_viewer_scope(
            x_user_office="o",
            x_user_department="d",
            x_user_max_classification=None,
        )
    assert exc_info.value.status_code == 422
    assert "X-User-Max-Classification" in exc_info.value.detail


async def test_get_viewer_scope_invalid_classification_raises_422():
    with pytest.raises(HTTPException) as exc_info:
        await get_viewer_scope(
            x_user_office="o",
            x_user_department="d",
            x_user_max_classification="top-secret",
        )
    assert exc_info.value.status_code == 422


async def test_get_viewer_scope_groups_omitted_yields_empty_tuple():
    v = await get_viewer_scope(
        x_user_office="o",
        x_user_department="d",
        x_user_max_classification="internal",
        x_user_groups=None,
    )
    assert v.groups == ()


async def test_get_viewer_scope_strips_whitespace_in_groups():
    v = await get_viewer_scope(
        x_user_office="o",
        x_user_department="d",
        x_user_max_classification="internal",
        x_user_groups=" a , b , ,c ",
    )
    assert v.groups == ("a", "b", "c")


# ── DocumentScopeModel (API) ───────────────────────────────────────────


def test_document_scope_model_to_domain_round_trip():
    m = DocumentScopeModel(
        office="cdmx-roma",
        department="compliance",
        classification="confidential",
        groups=["aml-team"],
    )
    domain = m.to_domain()
    assert isinstance(domain, DocumentScope)
    assert domain.office == "cdmx-roma"
    assert domain.classification == "confidential"
    assert domain.groups == ("aml-team",)


def test_document_scope_model_normalises_classification_case():
    m = DocumentScopeModel(
        office="o", department="d", classification="CONFIDENTIAL"
    )
    assert m.classification == "confidential"


def test_document_scope_model_rejects_invalid_classification():
    from pydantic import ValidationError

    with pytest.raises(ValidationError):
        DocumentScopeModel(
            office="o", department="d", classification="ultra-restricted"
        )


def test_document_scope_model_requires_office():
    from pydantic import ValidationError

    with pytest.raises(ValidationError):
        DocumentScopeModel(office="", department="d", classification="internal")
