import importlib.util
from pathlib import Path
import unittest

import sqlalchemy as sa
from fastapi import HTTPException
from alembic.migration import MigrationContext
from alembic.operations import Operations
from pydantic import ValidationError
from sqlalchemy.orm import sessionmaker

from app.api.user import (
    add_country_to_folder,
    create_favorite_folder,
    get_favorite_folders,
    remove_country_from_folder,
)
from app.database import Base
from app.models.country import Country
from app.models.user import FavoriteCountry, User
from app.schemas.user import FavoriteFolderCreateRequest


def _load_migration():
    path = (
        Path(__file__).resolve().parents[2]
        / "alembic"
        / "versions"
        / "91c8a47f2d10_add_favorite_folders.py"
    )
    spec = importlib.util.spec_from_file_location("favorite_folders_migration", path)
    migration = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(migration)
    return migration


class FavoriteFolderTests(unittest.TestCase):
    def test_folder_name_is_trimmed_and_limited_to_twenty_characters(self):
        request = FavoriteFolderCreateRequest(name="  Travel  ")
        self.assertEqual(request.name, "Travel")

        with self.assertRaises(ValidationError):
            FavoriteFolderCreateRequest(name=" " * 4)
        with self.assertRaises(ValidationError):
            FavoriteFolderCreateRequest(name="x" * 21)

    def test_migration_creates_folder_and_membership_tables(self):
        migration = _load_migration()
        engine = sa.create_engine("sqlite:///:memory:")
        with engine.begin() as connection:
            connection.execute(sa.text("CREATE TABLE users (id INTEGER PRIMARY KEY)"))
            connection.execute(sa.text("CREATE TABLE countries (id INTEGER PRIMARY KEY)"))
            context = MigrationContext.configure(connection)
            with Operations.context(context):
                migration.upgrade()
            inspector = sa.inspect(connection)
            self.assertIn("favorite_folders", inspector.get_table_names())
            self.assertIn("favorite_folder_countries", inspector.get_table_names())
            self.assertEqual(
                {column["name"] for column in inspector.get_columns("favorite_folders")},
                {"id", "user_id", "name", "created_at"},
            )
            unique_constraints = inspector.get_unique_constraints("favorite_folders")
            self.assertIn("uq_user_favorite_folder_name", {
                constraint["name"] for constraint in unique_constraints
            })

    def setUp(self):
        self.engine = sa.create_engine("sqlite:///:memory:")
        Base.metadata.create_all(self.engine)
        self.session = sessionmaker(bind=self.engine)()
        self.user = User(email="owner@example.com", password_hash="test")
        self.other_user = User(email="other@example.com", password_hash="test")
        self.country = Country(
            name="Exampleland",
            code="EX",
            capital="Example City",
            region="Europe",
            flag_url="https://example.com/flag.png",
            latitude=1,
            longitude=2,
        )
        self.session.add_all([self.user, self.other_user, self.country])
        self.session.commit()

    def tearDown(self):
        self.session.close()
        self.engine.dispose()

    def test_custom_folder_membership_and_user_isolation(self):
        folder = create_favorite_folder(
            FavoriteFolderCreateRequest(name="  Trip  "),
            self.user,
            self.session,
        )
        self.assertEqual(folder.name, "Trip")

        with self.assertRaises(HTTPException) as error:
            add_country_to_folder(folder.id, self.country.id, self.other_user, self.session)
        self.assertEqual(error.exception.status_code, 404)

        add_country_to_folder(folder.id, self.country.id, self.user, self.session)
        response = get_favorite_folders(self.user, self.session)
        custom = next(item for item in response.folders if item.id == folder.id)
        self.assertEqual(custom.total, 1)
        self.assertEqual(custom.countries[0].region, "Europe")

        remove_country_from_folder(folder.id, self.country.id, self.user, self.session)
        response = get_favorite_folders(self.user, self.session)
        custom = next(item for item in response.folders if item.id == folder.id)
        self.assertEqual(custom.total, 0)

    def test_system_folder_zero_uses_legacy_favorites(self):
        add_country_to_folder(0, self.country.id, self.user, self.session)
        favorite = self.session.query(FavoriteCountry).one()
        self.assertEqual(favorite.user_id, self.user.id)

        response = get_favorite_folders(self.user, self.session)
        system_folder = response.folders[0]
        self.assertEqual(system_folder.id, 0)
        self.assertEqual(system_folder.total, 1)
        self.assertEqual(system_folder.countries[0].region, "Europe")

        remove_country_from_folder(0, self.country.id, self.user, self.session)
        self.assertEqual(self.session.query(FavoriteCountry).count(), 0)
