"""Tests for the Reciprocal Rank Fusion utility used by hybrid retrieval."""

from __future__ import annotations

from uuid import uuid4

import pytest

from rag_service.application.hybrid import reciprocal_rank_fusion
from rag_service.storage.base import ChunkRecord


def _chunk(label: str) -> ChunkRecord:
    return ChunkRecord(
        id=uuid4(),
        document_id=uuid4(),
        content=label,
        content_hash="0" * 64,
        embedding=[0.0] * 8,
        chunk_index=0,
    )


def test_rrf_empty_inputs():
    assert reciprocal_rank_fusion(dense=[], sparse=[], k=60) == []


def test_rrf_dense_only_preserves_order():
    a, b, c = _chunk("A"), _chunk("B"), _chunk("C")
    fused = reciprocal_rank_fusion(
        dense=[(a, 0.9), (b, 0.7), (c, 0.5)],
        sparse=[],
        k=60,
    )
    assert [chunk.content for chunk, _ in fused] == ["A", "B", "C"]


def test_rrf_sparse_only_preserves_order():
    a, b, c = _chunk("A"), _chunk("B"), _chunk("C")
    fused = reciprocal_rank_fusion(
        dense=[],
        sparse=[(a, 12.3), (b, 9.1), (c, 4.5)],
        k=60,
    )
    assert [chunk.content for chunk, _ in fused] == ["A", "B", "C"]


def test_rrf_chunk_appearing_in_both_gets_summed_score():
    a = _chunk("A")
    b = _chunk("B")

    # A is rank 1 in dense and rank 2 in sparse → score = 1/(60+1) + 1/(60+2)
    # B is rank 2 in dense and rank 1 in sparse → score = 1/(60+2) + 1/(60+1)
    # By symmetry, both end up with identical scores; A wins ties because
    # it was seen first in the dense iteration (stable sort).
    fused = reciprocal_rank_fusion(
        dense=[(a, 0.9), (b, 0.7)],
        sparse=[(b, 0.8), (a, 0.5)],
        k=60,
    )
    assert {chunk.content for chunk, _ in fused} == {"A", "B"}
    # Both fused scores should be equal and equal to 1/61 + 1/62.
    expected = 1 / 61 + 1 / 62
    for _chunk_obj, score in fused:
        assert score == pytest.approx(expected)


def test_rrf_unique_chunks_from_each_list_appear_once():
    a, b, c, d = _chunk("A"), _chunk("B"), _chunk("C"), _chunk("D")
    fused = reciprocal_rank_fusion(
        dense=[(a, 0.9), (b, 0.7)],
        sparse=[(c, 0.8), (d, 0.6)],
        k=60,
    )
    assert len(fused) == 4
    assert {chunk.content for chunk, _ in fused} == {"A", "B", "C", "D"}


def test_rrf_higher_rank_beats_lower_rank_in_same_list():
    a, b = _chunk("A"), _chunk("B")
    # Both appear only in dense; A at rank 1 should outrank B at rank 2.
    fused = reciprocal_rank_fusion(
        dense=[(a, 0.5), (b, 0.4)],
        sparse=[],
        k=60,
    )
    assert fused[0][0].content == "A"
    assert fused[1][0].content == "B"
    assert fused[0][1] > fused[1][1]


def test_rrf_k_parameter_changes_score_magnitude():
    a = _chunk("A")
    fused_small_k = reciprocal_rank_fusion(dense=[(a, 0.9)], sparse=[], k=1)
    fused_large_k = reciprocal_rank_fusion(dense=[(a, 0.9)], sparse=[], k=1000)
    # Smaller k = larger absolute scores at the top of the list.
    assert fused_small_k[0][1] > fused_large_k[0][1]


def test_rrf_chunk_in_both_outranks_unique_chunk_higher_in_one():
    # Common chunk: rank 3 in dense, rank 3 in sparse → 1/63 + 1/63 ≈ 0.0317
    # Unique chunk: rank 1 in dense only → 1/61 ≈ 0.0164
    # Common wins despite appearing later in each individual list.
    common = _chunk("COMMON")
    unique = _chunk("UNIQUE")
    fused = reciprocal_rank_fusion(
        dense=[(unique, 0.9), (_chunk("D1"), 0.8), (common, 0.6)],
        sparse=[(_chunk("S1"), 0.9), (_chunk("S2"), 0.8), (common, 0.5)],
        k=60,
    )
    assert fused[0][0].content == "COMMON"
