from types import SimpleNamespace
import importlib.util
import unittest
from pathlib import Path

from alembic.migration import MigrationContext
from alembic.operations import Operations
from pydantic import ValidationError
import sqlalchemy as sa

from app.models.country import Country, Metric
from app.recsys.config import (
    CRITERIA,
    TemperaturePreference as EngineTemperaturePreference,
    canonical_metric_key,
)
from app.recsys.engine import RecSysEngine
from app.schemas.recommend import (
    Preference,
    RecommendationCriterionExplanation,
    RecommendationExplanation,
    RecommendationItem,
    RecommendationRequest,
    TemperaturePreference,
)
from app.services.recsys_adapter import RecSysAdapter


def _load_metric_key_migration():
    migration_path = (
        Path(__file__).resolve().parents[2]
        / "alembic"
        / "versions"
        / "d64f3b8c2a91_canonicalize_recommendation_metric_keys.py"
    )
    spec = importlib.util.spec_from_file_location("metric_key_migration", migration_path)
    migration = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(migration)
    return migration


def _load_cleanliness_migration():
    migration_path = (
        Path(__file__).resolve().parents[2]
        / "alembic"
        / "versions"
        / "04be9d73c2a8_rename_pollution_metric_to_cleanliness.py"
    )
    spec = importlib.util.spec_from_file_location("cleanliness_metric_migration", migration_path)
    migration = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(migration)
    return migration


class _FakeQuery:
    def __init__(self, records):
        self.records = records

    def filter(self, *_conditions):
        return self

    def all(self):
        return self.records


class _FakeDatabase:
    def __init__(self, country, metrics):
        self.country = country
        self.metrics = metrics

    def query(self, model):
        if model is Country:
            return _FakeQuery([self.country])
        if model is Metric:
            return _FakeQuery(self.metrics)
        raise AssertionError(f"Unexpected model query: {model}")


class TestRecommendationContract(unittest.TestCase):
    def test_seed_metric_names_are_adapted_and_temperature_is_available(self):
        country = SimpleNamespace(id=1, name="United States")
        metric_types = {
            "crime": 40.0,
            "safety": 60.0,
            "healthcare": 70.0,
            "pollution": 30.0,
            "cost_of_living": 50.0,
            "rent": 30.0,
            "purchasing_power": 90.0,
            "property_price_to_income": 15.0,
            "climate": 80.0,
            "internet_speed": 100.0,
            "traffic": 20.0,
            "visa_score": 70.0,
        }
        metrics = [
            SimpleNamespace(metric_type=metric_type, value=value)
            for metric_type, value in metric_types.items()
        ]
        adapter = RecSysAdapter(_FakeDatabase(country, metrics), year=2025)

        data_frame = adapter._load_data_from_db()

        for metric_type in metric_types:
            self.assertIn(canonical_metric_key(metric_type), data_frame.columns)
        self.assertNotIn("Rent Index", data_frame.columns)
        self.assertIsNotNone(data_frame.loc[0, "climate_avg_temp"])

        engine = RecSysEngine(year=2025)
        engine._raw_df = data_frame
        temperature_fit = engine._temperature_fit(
            data_frame,
            EngineTemperaturePreference(enabled=True, target_temp=0.0),
        )
        self.assertLess(temperature_fit.iloc[0], 1.0)

        preferences = [
            {"metric": metric, "priority": 5, "enabled": True}
            for metric in CRITERIA
        ]
        recommendations = adapter.recommend(
            preferences,
            temperature_pref={"enabled": True, "target_temp": 20.0},
            top_n=1,
        )
        self.assertEqual(len(recommendations), 1)

    def test_enabled_criteria_and_optional_temperature_match_backend_contract(self):
        request = RecommendationRequest(
            preferences=[
                Preference(metric="rent_index", priority=3, enabled=True),
                Preference(metric="climate", priority=5, enabled=False),
            ],
            temperature_preference=TemperaturePreference(target=20.0, enabled=True),
        )

        self.assertTrue(request.preferences[0].enabled)
        self.assertFalse(request.preferences[1].enabled)
        self.assertEqual(request.temperature_preference.target, 20.0)

    def test_recommendation_response_accepts_detailed_explanation(self):
        explanation = RecommendationExplanation(
            criteria=[RecommendationCriterionExplanation(
                metric_key="safety",
                group="Safety & Health",
                raw_value=82.5,
                normalized_score=91.0,
                priority=8,
                weight=0.62,
                direction="higher",
                weighted_log_contribution=-0.059,
            )],
            temperature={"target": 20.0, "fit": 0.97, "weight": 0.08},
            summary="Calculated from enabled priorities.",
        )
        item = RecommendationItem(
            country_id=1,
            name="Portugal",
            score=84.3,
            breakdown={"safety": 91.0},
            confidence=1.0,
            explanation=explanation,
        )

        self.assertEqual(item.explanation.criteria[0].priority, 8)
        self.assertEqual(item.explanation.temperature["target"], 20.0)

    def test_backend_rejects_unknown_or_all_disabled_criteria(self):
        with self.assertRaises(ValidationError):
            Preference(metric="unknown", priority=5, enabled=True)

        with self.assertRaises(ValidationError):
            RecommendationRequest(
                preferences=[Preference(metric="rent_index", priority=5, enabled=False)]
            )

    def test_legacy_rent_metric_is_normalized_to_the_canonical_key(self):
        legacy_request = RecommendationRequest(
            preferences=[Preference(metric="rent", priority=5, enabled=True)]
        )

        self.assertEqual(legacy_request.preferences[0].metric, "rent_index")
        self.assertEqual(canonical_metric_key("Rent Index"), "rent_index")

    def test_legacy_pollution_metric_is_normalized_to_cleanliness(self):
        legacy_request = RecommendationRequest(
            preferences=[Preference(metric="pollution", priority=5, enabled=True)]
        )

        self.assertEqual(legacy_request.preferences[0].metric, "cleanliness")
        self.assertEqual(canonical_metric_key("Pollution Index"), "cleanliness")

    def test_pollution_database_rows_and_preferences_migrate_to_cleanliness(self):
        migration = _load_cleanliness_migration()
        metadata = sa.MetaData()
        metrics = sa.Table(
            "metrics",
            metadata,
            sa.Column("id", sa.Integer, primary_key=True),
            sa.Column("country_id", sa.Integer, nullable=False),
            sa.Column("year", sa.Integer, nullable=False),
            sa.Column("metric_type", sa.String(50), nullable=False),
            sa.Column("value", sa.Float, nullable=False),
        )
        user_preferences = sa.Table(
            "user_preferences",
            metadata,
            sa.Column("id", sa.Integer, primary_key=True),
            sa.Column("user_id", sa.Integer, nullable=False),
            sa.Column("metric_type", sa.String(50), nullable=False),
            sa.Column("priority", sa.Integer, nullable=False),
            sa.Column("enabled", sa.Boolean, nullable=False),
            sa.UniqueConstraint("user_id", "metric_type"),
        )
        migration_engine = sa.create_engine("sqlite:///:memory:")

        with migration_engine.begin() as connection:
            metadata.create_all(connection)
            connection.execute(metrics.insert(), [
                {"id": 1, "country_id": 1, "year": 2025, "metric_type": "pollution", "value": 35.6},
                {"id": 2, "country_id": 1, "year": 2025, "metric_type": "cleanliness", "value": 35.6},
                {"id": 3, "country_id": 2, "year": 2025, "metric_type": "Pollution Index", "value": 42.0},
            ])
            connection.execute(user_preferences.insert(), [
                {"id": 1, "user_id": 1, "metric_type": "pollution", "priority": 3, "enabled": False},
                {"id": 2, "user_id": 1, "metric_type": "cleanliness", "priority": 8, "enabled": True},
                {"id": 3, "user_id": 2, "metric_type": "Pollution Index", "priority": 4, "enabled": True},
            ])

            migration.op = Operations(MigrationContext.configure(connection))
            migration.upgrade()
            metric_rows = connection.execute(
                sa.select(metrics.c.country_id, metrics.c.metric_type, metrics.c.value)
                .order_by(metrics.c.country_id)
            ).all()
            preference_rows = connection.execute(
                sa.select(
                    user_preferences.c.user_id,
                    user_preferences.c.metric_type,
                    user_preferences.c.priority,
                    user_preferences.c.enabled,
                ).order_by(user_preferences.c.user_id)
            ).all()

        self.assertEqual(
            metric_rows,
            [(1, "cleanliness", 35.6), (2, "cleanliness", 42.0)],
        )
        self.assertEqual(
            preference_rows,
            [(1, "cleanliness", 8, True), (2, "cleanliness", 4, True)],
        )

        with migration_engine.begin() as connection:
            migration.op = Operations(MigrationContext.configure(connection))
            migration.downgrade()
            legacy_metric_keys = connection.execute(
                sa.select(metrics.c.metric_type).distinct()
            ).scalars().all()
            legacy_preference_keys = connection.execute(
                sa.select(user_preferences.c.metric_type).distinct()
            ).scalars().all()

        self.assertEqual(legacy_metric_keys, ["pollution"])
        self.assertEqual(legacy_preference_keys, ["pollution"])

    def test_data_migration_canonicalizes_legacy_rows_without_duplicate_conflicts(self):
        migration = _load_metric_key_migration()
        metadata = sa.MetaData()
        metrics = sa.Table(
            "metrics",
            metadata,
            sa.Column("id", sa.Integer, primary_key=True),
            sa.Column("country_id", sa.Integer, nullable=False),
            sa.Column("year", sa.Integer, nullable=False),
            sa.Column("metric_type", sa.String(50), nullable=False),
            sa.Column("value", sa.Float, nullable=False),
        )
        user_preferences = sa.Table(
            "user_preferences",
            metadata,
            sa.Column("id", sa.Integer, primary_key=True),
            sa.Column("user_id", sa.Integer, nullable=False),
            sa.Column("metric_type", sa.String(50), nullable=False),
            sa.Column("priority", sa.Integer, nullable=False),
            sa.Column("enabled", sa.Boolean, nullable=False),
            sa.UniqueConstraint("user_id", "metric_type"),
        )
        migration_engine = sa.create_engine("sqlite:///:memory:")

        with migration_engine.begin() as connection:
            metadata.create_all(connection)
            connection.execute(metrics.insert(), [
                {"id": 1, "country_id": 1, "year": 2025, "metric_type": "rent", "value": 30.0},
                {"id": 2, "country_id": 1, "year": 2025, "metric_type": "rent_index", "value": 31.0},
                {"id": 3, "country_id": 2, "year": 2025, "metric_type": "rent", "value": 22.0},
                {"id": 4, "country_id": 3, "year": 2025, "metric_type": "Rent Index", "value": 18.0},
            ])
            connection.execute(user_preferences.insert(), [
                {"id": 1, "user_id": 1, "metric_type": "rent", "priority": 3, "enabled": False},
                {"id": 2, "user_id": 1, "metric_type": "rent_index", "priority": 8, "enabled": True},
                {"id": 3, "user_id": 2, "metric_type": "rent", "priority": 4, "enabled": False},
                {"id": 4, "user_id": 3, "metric_type": "Rent Index", "priority": 6, "enabled": True},
            ])

            migration.op = Operations(MigrationContext.configure(connection))
            migration.upgrade()

            metric_rows = connection.execute(
                sa.select(metrics.c.country_id, metrics.c.metric_type, metrics.c.value)
                .order_by(metrics.c.country_id)
            ).all()
            preference_rows = connection.execute(
                sa.select(
                    user_preferences.c.user_id,
                    user_preferences.c.metric_type,
                    user_preferences.c.priority,
                    user_preferences.c.enabled,
                ).order_by(user_preferences.c.user_id)
            ).all()

        self.assertEqual(
            metric_rows,
            [
                (1, "rent_index", 31.0),
                (2, "rent_index", 22.0),
                (3, "rent_index", 18.0),
            ],
        )
        self.assertEqual(
            preference_rows,
            [(1, "rent_index", 8, True), (2, "rent_index", 4, False), (3, "rent_index", 6, True)],
        )

        with migration_engine.begin() as connection:
            migration.op = Operations(MigrationContext.configure(connection))
            migration.downgrade()
            downgraded_metric_keys = connection.execute(
                sa.select(metrics.c.metric_type).distinct()
            ).scalars().all()
            downgraded_preference_keys = connection.execute(
                sa.select(user_preferences.c.metric_type).distinct()
            ).scalars().all()

        self.assertEqual(downgraded_metric_keys, ["rent"])
        self.assertEqual(downgraded_preference_keys, ["rent"])


if __name__ == "__main__":
    unittest.main()
