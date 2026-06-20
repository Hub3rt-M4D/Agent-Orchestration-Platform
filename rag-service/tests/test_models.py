import pytest
from pydantic import ValidationError

from rag_service.domain.models import (
    AskRequest,
    DocumentStatusEnum,
    IngestRequest,
    RetrieveRequest,
)


def test_document_status_enum_values():
    assert DocumentStatusEnum.queued == "queued"
    assert DocumentStatusEnum.processing == "processing"
    assert DocumentStatusEnum.ready == "ready"
    assert DocumentStatusEnum.failed == "failed"


def test_retrieve_request_rejects_empty_query():
    with pytest.raises(ValidationError):
        RetrieveRequest(query="")


def test_retrieve_request_top_k_bounds():
    with pytest.raises(ValidationError):
        RetrieveRequest(query="hello", top_k=0)
    with pytest.raises(ValidationError):
        RetrieveRequest(query="hello", top_k=101)


def test_retrieve_request_similarity_threshold_bounds():
    with pytest.raises(ValidationError):
        RetrieveRequest(query="hello", similarity_threshold=-0.1)
    with pytest.raises(ValidationError):
        RetrieveRequest(query="hello", similarity_threshold=1.1)


def test_retrieve_request_optional_fields_default_to_none():
    request = RetrieveRequest(query="hello")
    assert request.top_k is None
    assert request.similarity_threshold is None
    assert request.max_context_tokens is None


def test_ingest_request_filename_required():
    with pytest.raises(ValidationError):
        IngestRequest(filename="", content_base64="abc")


def test_ingest_request_content_required():
    with pytest.raises(ValidationError):
        IngestRequest(filename="doc.pdf", content_base64="")


def test_ask_request_temperature_bounds():
    with pytest.raises(ValidationError):
        AskRequest(query="hello", temperature=-0.1)
    with pytest.raises(ValidationError):
        AskRequest(query="hello", temperature=2.5)


def test_ask_request_max_response_tokens_bounds():
    with pytest.raises(ValidationError):
        AskRequest(query="hello", max_response_tokens=0)
    with pytest.raises(ValidationError):
        AskRequest(query="hello", max_response_tokens=10000)
