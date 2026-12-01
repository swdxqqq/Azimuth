"""Track when country news was fetched.

Revision ID: a84d2f6c91b3
Revises: 04be9d73c2a8
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "a84d2f6c91b3"
down_revision: Union[str, Sequence[str], None] = "04be9d73c2a8"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.add_column(
        "countries",
        sa.Column(
            "news_cache_fetched_at",
            sa.DateTime(timezone=True),
            nullable=True,
        ),
    )


def downgrade() -> None:
    op.drop_column("countries", "news_cache_fetched_at")
