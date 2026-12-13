"""add temperature preference fields to users

Revision ID: b7e4c1a2d3f4
Revises: 91c8a47f2d10
Create Date: 2026-12-13 12:00:00.000000
"""
from alembic import op
import sqlalchemy as sa


# revision identifiers, used by Alembic.
revision = "b7e4c1a2d3f4"
down_revision = "91c8a47f2d10"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column("users", sa.Column("temperature_target", sa.Float(), nullable=True))
    op.add_column("users", sa.Column("temperature_enabled", sa.Boolean(), nullable=True))
    op.add_column(
        "users", sa.Column("preferences_updated_at", sa.DateTime(timezone=True), nullable=True)
    )


def downgrade() -> None:
    op.drop_column("users", "preferences_updated_at")
    op.drop_column("users", "temperature_enabled")
    op.drop_column("users", "temperature_target")
