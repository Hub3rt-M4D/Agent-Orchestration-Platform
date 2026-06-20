"""Add documents.markdown_content for canonical Markdown intermediate

Revision ID: 0003
Revises: 0002
Create Date: 2026-05-21

Stores the parser output (canonical Markdown) alongside the raw bytes
so chunk regeneration doesn't require re-parsing the original format.
Nullable because document creation predates the background-ingestion
parse step.
"""

from collections.abc import Sequence

import sqlalchemy as sa
from alembic import op

revision: str = "0003"
down_revision: str | None = "0002"
branch_labels: str | Sequence[str] | None = None
depends_on: str | Sequence[str] | None = None


def upgrade() -> None:
    op.add_column(
        "documents",
        sa.Column("markdown_content", sa.Text(), nullable=True),
    )


def downgrade() -> None:
    op.drop_column("documents", "markdown_content")
