"""Add scope columns to documents and chunks

Revision ID: 0002
Revises: 0001
Create Date: 2026-05-20

Adds the Phase 1 data-scoping model:
  - office, department, classification (text)
  - groups (text[])

on both `documents` and `chunks`. Chunks inherit their parent
document's scope at ingestion time so retrieval can pre-filter at
the WHERE clause level without joining back to the document.

Indexes:
  - btree(office, department, classification) on chunks for the
    most common AND filter combination.
  - GIN(groups) on chunks for fast array-overlap queries.

Existing rows (pgvector dev databases that already ran 0001) get
the defaults: office='all', department='all', classification='internal',
groups='{}'.
"""

from collections.abc import Sequence

import sqlalchemy as sa
from alembic import op
from sqlalchemy.dialects.postgresql import ARRAY

revision: str = "0002"
down_revision: str | None = "0001"
branch_labels: str | Sequence[str] | None = None
depends_on: str | Sequence[str] | None = None


def upgrade() -> None:
    for table in ("documents", "chunks"):
        op.add_column(
            table,
            sa.Column("office", sa.Text(), nullable=False, server_default=sa.text("'all'")),
        )
        op.add_column(
            table,
            sa.Column(
                "department", sa.Text(), nullable=False, server_default=sa.text("'all'")
            ),
        )
        op.add_column(
            table,
            sa.Column(
                "classification",
                sa.Text(),
                nullable=False,
                server_default=sa.text("'internal'"),
            ),
        )
        op.add_column(
            table,
            sa.Column(
                "groups",
                ARRAY(sa.Text()),
                nullable=False,
                server_default=sa.text("ARRAY[]::text[]"),
            ),
        )

    op.create_index(
        "chunks_scope_idx",
        "chunks",
        ["office", "department", "classification"],
    )
    op.execute("CREATE INDEX chunks_groups_idx ON chunks USING GIN (groups)")


def downgrade() -> None:
    op.execute("DROP INDEX IF EXISTS chunks_groups_idx")
    op.drop_index("chunks_scope_idx", table_name="chunks")
    for table in ("chunks", "documents"):
        op.drop_column(table, "groups")
        op.drop_column(table, "classification")
        op.drop_column(table, "department")
        op.drop_column(table, "office")
