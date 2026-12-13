import importlib.util
from pathlib import Path
import unittest

import sqlalchemy as sa
from sqlalchemy.orm import sessionmaker

from app.api.user import get_preferences, update_preferences
from app.database import Base
from app.models.user import User
from app.schemas.recommend import Preference, TemperaturePreference
from app.schemas.user import PreferencesUpdateRequest


def _load_migration():
    path = (
        Path(__file__).resolve().parents[2]
        / "alembic"
        / "versions"
        / "b7e4c1a2d3f4_add_temperature_preference_to_users.py"
    )
    spec = importlib.util.spec_from_file_location("temperature_preference_migration", path)
    migration = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(migration)
    return migration


class UserPreferencesTests(unittest.TestCase):
    def setUp(self):
        self.engine = sa.create_engine("sqlite:///:memory:")
        Base.metadata.create_all(self.engine)
        self.session = sessionmaker(bind=self.engine)()
        self.user = User(email="prefs@example.com", password_hash="test")
        self.session.add(self.user)
        self.session.commit()

    def tearDown(self):
        self.session.close()
        self.engine.dispose()

    def test_temperature_preference_is_persisted_and_returned(self):
        request = PreferencesUpdateRequest(
            preferences=[Preference(metric="safety", priority=8, enabled=True)],
            temperature_preference=TemperaturePreference(target=21.5, enabled=True),
        )

        update_preferences(request=request, current_user=self.user, db=self.session)
        self.session.expire_all()

        response = get_preferences(current_user=self.user, db=self.session)
        self.assertEqual(response.temperature_preference.target, 21.5)
        self.assertTrue(response.temperature_preference.enabled)
        self.assertIsNotNone(response.updated_at)
        self.assertEqual([pref.metric for pref in response.preferences], ["safety"])

    def test_temperature_preference_can_be_cleared(self):
        self.user.temperature_target = 18.0
        self.user.temperature_enabled = True
        self.session.commit()

        request = PreferencesUpdateRequest(
            preferences=[Preference(metric="safety", priority=5, enabled=True)],
            temperature_preference=None,
        )
        update_preferences(request=request, current_user=self.user, db=self.session)
        self.session.expire_all()

        response = get_preferences(current_user=self.user, db=self.session)
        self.assertIsNone(response.temperature_preference)

    def test_migration_adds_temperature_columns_to_users(self):
        migration = _load_migration()
        engine = sa.create_engine("sqlite:///:memory:")
        with engine.begin() as connection:
            connection.execute(sa.text("CREATE TABLE users (id INTEGER PRIMARY KEY)"))
            from alembic.migration import MigrationContext
            from alembic.operations import Operations

            context = MigrationContext.configure(connection)
            with Operations.context(context):
                migration.upgrade()
            columns = {column["name"] for column in sa.inspect(connection).get_columns("users")}

        self.assertTrue({"temperature_target", "temperature_enabled", "preferences_updated_at"} <= columns)


if __name__ == "__main__":
    unittest.main()
