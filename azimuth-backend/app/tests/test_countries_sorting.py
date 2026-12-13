import unittest

import sqlalchemy as sa
from fastapi import HTTPException
from sqlalchemy.orm import sessionmaker

from app.api.countries import get_countries
from app.constants import ACTIVE_METRICS_YEAR
from app.database import Base
from app.models.country import Country, Metric


class CountriesSortingTests(unittest.TestCase):
    def setUp(self):
        self.engine = sa.create_engine("sqlite:///:memory:")
        Base.metadata.create_all(self.engine)
        self.session = sessionmaker(bind=self.engine)()
        self.session.add_all([
            Country(name="Alpha", code="AA", capital="A", region="Europe", flag_url="", latitude=1, longitude=1),
            Country(name="Beta", code="BB", capital="B", region="Europe", flag_url="", latitude=2, longitude=2),
            Country(name="Gamma", code="GG", capital="G", region="Asia", flag_url="", latitude=3, longitude=3),
        ])
        self.session.flush()
        alpha, beta, gamma = self.session.query(Country).order_by(Country.id).all()
        self.session.add_all([
            Metric(country_id=alpha.id, year=ACTIVE_METRICS_YEAR, metric_type="safety", value=50.0, source="test"),
            Metric(country_id=beta.id, year=ACTIVE_METRICS_YEAR, metric_type="safety", value=80.0, source="test"),
            Metric(country_id=gamma.id, year=ACTIVE_METRICS_YEAR, metric_type="safety", value=30.0, source="test"),
        ])
        self.session.commit()

    def tearDown(self):
        self.session.close()
        self.engine.dispose()

    def _names(self, **kwargs):
        response = get_countries(page=1, limit=10, region=None, db=self.session, **kwargs)
        return [country.name for country in response.countries]

    def test_sorts_by_name_ascending_by_default(self):
        self.assertEqual(self._names(sort_by="name", order="asc"), ["Alpha", "Beta", "Gamma"])

    def test_sorts_by_name_descending(self):
        self.assertEqual(self._names(sort_by="name", order="desc"), ["Gamma", "Beta", "Alpha"])

    def test_sorts_by_metric_descending(self):
        self.assertEqual(self._names(sort_by="safety", order="desc"), ["Beta", "Alpha", "Gamma"])

    def test_sorts_by_metric_ascending(self):
        self.assertEqual(self._names(sort_by="safety", order="asc"), ["Gamma", "Alpha", "Beta"])

    def test_countries_without_metric_value_are_last(self):
        alpha = self.session.query(Country).filter(Country.name == "Alpha").one()
        self.session.query(Metric).filter(Metric.country_id == alpha.id).delete()
        self.session.commit()

        self.assertEqual(self._names(sort_by="safety", order="asc"), ["Gamma", "Beta", "Alpha"])
        self.assertEqual(self._names(sort_by="safety", order="desc"), ["Beta", "Gamma", "Alpha"])

    def test_region_filter_is_combined_with_metric_sorting(self):
        response = get_countries(
            page=1, limit=10, region="Europe", sort_by="safety", order="desc", db=self.session
        )
        self.assertEqual([country.name for country in response.countries], ["Beta", "Alpha"])

    def test_unsupported_sort_key_is_rejected(self):
        with self.assertRaises(HTTPException) as context:
            get_countries(page=1, limit=10, region=None, sort_by="unknown", order="asc", db=self.session)
        self.assertEqual(context.exception.status_code, 422)

    def test_unsupported_order_is_rejected(self):
        with self.assertRaises(HTTPException) as context:
            get_countries(page=1, limit=10, region=None, sort_by="name", order="sideways", db=self.session)
        self.assertEqual(context.exception.status_code, 422)


if __name__ == "__main__":
    unittest.main()
