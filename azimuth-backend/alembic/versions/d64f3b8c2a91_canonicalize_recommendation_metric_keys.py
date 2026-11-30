"""Canonicalize legacy rent metric identifiers.

Revision ID: d64f3b8c2a91
Revises: c421e8a76b35
"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


revision: str = "d64f3b8c2a91"
down_revision: Union[str, Sequence[str], None] = "c421e8a76b35"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def canonicalize_metric_type(
    connection,
    table_name: str,
    scope_columns: Sequence[str],
    source_key: str,
    canonical_key: str,
) -> None:
    """Rename legacy metric rows, preferring an existing canonical duplicate."""
    metric_table = sa.table(
        table_name,
        sa.column("id", sa.Integer()),
        sa.column("metric_type", sa.String(length=50)),
        *(sa.column(column_name) for column_name in scope_columns),
    )
    legacy_rows = connection.execute(
        sa.select(
            metric_table.c.id,
            *(metric_table.c[column_name] for column_name in scope_columns),
        ).where(metric_table.c.metric_type == source_key)
    ).mappings().all()

    for row in legacy_rows:
        same_scope = [
            metric_table.c[column_name] == row[column_name]
            for column_name in scope_columns
        ]
        canonical_exists = connection.execute(
            sa.select(metric_table.c.id)
            .where(metric_table.c.metric_type == canonical_key, *same_scope)
            .limit(1)
        ).first()
        if canonical_exists:
            connection.execute(
                sa.delete(metric_table).where(metric_table.c.id == row["id"])
            )
        else:
            connection.execute(
                sa.update(metric_table)
                .where(metric_table.c.id == row["id"])
                .values(metric_type=canonical_key)
            )


def upgrade() -> None:
    connection = op.get_bind()
    for legacy_key in ("rent", "Rent Index"):
        canonicalize_metric_type(
            connection,
            table_name="metrics",
            scope_columns=("country_id", "year"),
            source_key=legacy_key,
            canonical_key="rent_index",
        )
        canonicalize_metric_type(
            connection,
            table_name="user_preferences",
            scope_columns=("user_id",),
            source_key=legacy_key,
            canonical_key="rent_index",
        )


def downgrade() -> None:
    connection = op.get_bind()
    canonicalize_metric_type(
        connection,
        table_name="metrics",
        scope_columns=("country_id", "year"),
        source_key="rent_index",
        canonical_key="rent",
    )
    canonicalize_metric_type(
        connection,
        table_name="user_preferences",
        scope_columns=("user_id",),
        source_key="rent_index",
        canonical_key="rent",
    )
