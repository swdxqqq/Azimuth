"""Add user-owned favorite folders.

Revision ID: 91c8a47f2d10
Revises: a84d2f6c91b3
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "91c8a47f2d10"
down_revision: Union[str, Sequence[str], None] = "a84d2f6c91b3"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "favorite_folders",
        sa.Column("id", sa.Integer(), primary_key=True),
        sa.Column("user_id", sa.Integer(), sa.ForeignKey("users.id", ondelete="CASCADE"), nullable=False),
        sa.Column("name", sa.String(length=20), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
        sa.UniqueConstraint("user_id", "name", name="uq_user_favorite_folder_name"),
    )
    op.create_index("ix_favorite_folders_id", "favorite_folders", ["id"])
    op.create_table(
        "favorite_folder_countries",
        sa.Column(
            "folder_id", sa.Integer(),
            sa.ForeignKey("favorite_folders.id", ondelete="CASCADE"),
            primary_key=True,
        ),
        sa.Column(
            "country_id", sa.Integer(),
            sa.ForeignKey("countries.id", ondelete="CASCADE"),
            primary_key=True,
        ),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now(), nullable=False),
    )


def downgrade() -> None:
    op.drop_table("favorite_folder_countries")
    op.drop_index("ix_favorite_folders_id", table_name="favorite_folders")
    op.drop_table("favorite_folders")
