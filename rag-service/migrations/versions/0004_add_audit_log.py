"""Add audit_log table for retrieval/ask compliance trace

Revision ID: 0004
Revises: 0003
Create Date: 2026-05-21

Required for banking compliance: every retrieval against the corpus
must be traceable back to (who, what, what they got, when, latency).
Viewer scope is snapshotted at request time so changes to the viewer's
profile later don't rewrite history. Append-only.

Indexes:
  - btree(timestamp DESC) for "most recent N events" admin queries
  - btree(viewer_office, viewer_department, timestamp DESC) for
    per-tenant compliance pulls.
"""

from collections.abc import Sequence

import sqlalchemy as sa
from alembic import op
from sqlalchemy.dialects.postgresql import ARRAY, JSONB
from sqlalchemy.dialects.postgresql import UUID as PgUUID

revision: str = "0004"
down_revision: str | None = "0003"
branch_labels: str | Sequence[str] | None = None
depends_on: str | Sequence[str] | None = None


def upgrade() -> None:
    op.create_table(
        "audit_log",
        sa.Column(
            "id",
            PgUUID(as_uuid=True),
            primary_key=True,
            server_default=sa.text("gen_random_uuid()"),
        ),
        sa.Column(
            "timestamp",
            sa.TIMESTAMP(timezone=True),
            nullable=False,
            server_default=sa.text("NOW()"),
        ),
        sa.Column("endpoint", sa.Text(), nullable=False),
        sa.Column("query", sa.Text(), nullable=False),
        sa.Column("viewer_office", sa.Text(), nullable=False),
        sa.Column("viewer_department", sa.Text(), nullable=False),
        sa.Column("viewer_max_classification", sa.Text(), nullable=False),
        sa.Column(
            "viewer_groups",
            ARRAY(sa.Text()),
            nullable=False,
            server_default=sa.text("ARRAY[]::text[]"),
        ),
        sa.Column("chunks_returned", sa.Integer(), nullable=False),
        sa.Column(
            "chunk_ids",
            ARRAY(PgUUID(as_uuid=True)),
            nullable=False,
            server_default=sa.text("ARRAY[]::uuid[]"),
        ),
        sa.Column(
            "document_ids",
            ARRAY(PgUUID(as_uuid=True)),
            nullable=False,
            server_default=sa.text("ARRAY[]::uuid[]"),
        ),
        sa.Column("top_score", sa.Float(), nullable=True),
        sa.Column("latency_ms", sa.Integer(), nullable=False),
        sa.Column(
            "extra",
            JSONB(),
            nullable=False,
            server_default=sa.text("'{}'::jsonb"),
        ),
    )
    op.execute(
        "CREATE INDEX audit_log_timestamp_idx ON audit_log (timestamp DESC)"
    )
    op.execute(
        "CREATE INDEX audit_log_viewer_idx ON audit_log "
        "(viewer_office, viewer_department, timestamp DESC)"
    )


def downgrade() -> None:
    op.execute("DROP INDEX IF EXISTS audit_log_viewer_idx")
    op.execute("DROP INDEX IF EXISTS audit_log_timestamp_idx")
    op.drop_table("audit_log")
