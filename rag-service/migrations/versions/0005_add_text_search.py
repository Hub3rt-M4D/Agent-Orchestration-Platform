"""Add GIN index over to_tsvector(content) for BM25-style text search

Revision ID: 0005
Revises: 0004
Create Date: 2026-05-21

Phase 4 introduces hybrid retrieval (dense + sparse + Reciprocal Rank
Fusion). The sparse path needs a fast full-text index. Postgres's
built-in to_tsvector + ts_rank_cd serve the role that Atlas Search
plays on the Mongo backend.

We use 'simple' configuration deliberately — the corpus is mixed
Spanish + English (and other languages later). 'simple' avoids
language-specific stemming, which works better than mis-stemming
a mixed corpus. If a deployment is single-language and wants
stemming, change the config in this migration.

The index is a functional GIN over the tsvector expression, so the
table itself doesn't grow (no generated column). The expression is
re-evaluated when needed but the GIN index covers the lookups.
"""

from collections.abc import Sequence

from alembic import op

revision: str = "0005"
down_revision: str | None = "0004"
branch_labels: str | Sequence[str] | None = None
depends_on: str | Sequence[str] | None = None


def upgrade() -> None:
    op.execute(
        "CREATE INDEX chunks_content_fts_idx "
        "ON chunks USING GIN (to_tsvector('simple', content))"
    )


def downgrade() -> None:
    op.execute("DROP INDEX IF EXISTS chunks_content_fts_idx")
