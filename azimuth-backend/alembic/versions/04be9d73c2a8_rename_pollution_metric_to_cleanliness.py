"""Rename the recommendation-facing pollution metric to cleanliness.

Revision ID: 04be9d73c2a8
Revises: d64f3b8c2a91
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "04be9d73c2a8"
down_revision: Union[str, Sequence[str], None] = "d64f3b8c2a91"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def rename_metric_type(
    connection,
    table_name: str,
    scope_columns: Sequence[str],
    source_key: str,
    canonical_key: str,
) -> None:
    """Rename legacy rows and discard only duplicates already stored canonically."""
    table = sa.table(
        table_name,
        sa.column("id", sa.Integer()),
        sa.column("metric_type", sa.String(length=50)),
        *(sa.column(name) for name in scope_columns),
    )
    rows = connection.execute(
        sa.select(
            table.c.id,
            *(table.c[name] for name in scope_columns),
        ).where(table.c.metric_type == source_key)
    ).mappings().all()

    for row in rows:
        same_scope = [table.c[name] == row[name] for name in scope_columns]
        already_canonical = connection.execute(
            sa.select(table.c.id)
            .where(table.c.metric_type == canonical_key, *same_scope)
            .limit(1)
        ).first()
        if already_canonical:
            connection.execute(sa.delete(table).where(table.c.id == row["id"]))
        else:
            connection.execute(
                sa.update(table)
                .where(table.c.id == row["id"])
                .values(metric_type=canonical_key)
            )


def upgrade() -> None:
    connection = op.get_bind()
    for legacy_key in ("pollution", "Pollution Index"):
        rename_metric_type(
            connection,
            table_name="metrics",
            scope_columns=("country_id", "year"),
            source_key=legacy_key,
            canonical_key="cleanliness",
        )
        rename_metric_type(
            connection,
            table_name="user_preferences",
            scope_columns=("user_id",),
            source_key=legacy_key,
            canonical_key="cleanliness",
        )


def downgrade() -> None:
    connection = op.get_bind()
    rename_metric_type(
        connection,
        table_name="metrics",
        scope_columns=("country_id", "year"),
        source_key="cleanliness",
        canonical_key="pollution",
    )
    rename_metric_type(
        connection,
        table_name="user_preferences",
        scope_columns=("user_id",),
        source_key="cleanliness",
        canonical_key="pollution",
    )
