from pathlib import Path

import pandas as pd
from sqlalchemy import create_engine
from sqlalchemy.orm import Session

import app.api.countries as countries_api
from app.constants import ACTIVE_METRICS_YEAR
from app.database import Base
from app.models.country import Country, Metric
from app.services.country_reference import load_hdi_data, load_reference_data
from app.services.metric_ranking import load_global_metric_ranks
from seed_data import import_metrics_for_year


def test_active_metric_year_and_default_purchasing_power_ranks_use_2026():
    assert ACTIVE_METRICS_YEAR == 2026

    data_dir = Path(__file__).resolve().parents[2] / "data"
    countries = [
        (1, "Qatar"),
        (2, "Oman"),
        (3, "United Kingdom"),
        (4, "Czech Republic"),
        (5, "Hong Kong (China)"),
        (6, "Taiwan"),
    ]

    default_ranks = load_global_metric_ranks(data_dir, countries)
    active_year_ranks = load_global_metric_ranks(data_dir, countries, year=2026)

    assert default_ranks == active_year_ranks
    assert default_ranks["purchasing_power"][1][1] == 155


def _session():
    engine = create_engine("sqlite://")
    Base.metadata.create_all(engine)
    return Session(engine)


def _germany():
    return Country(
        name="Germany",
        code="DE",
        capital="Berlin",
        region="Europe",
        flag_url="/assets/flags/DE - Germany.svg",
        latitude=0.0,
        longitude=0.0,
    )


def test_country_endpoints_use_active_year_without_changing_other_years(monkeypatch):
    session = _session()
    try:
        country = _germany()
        session.add(country)
        session.flush()
        session.add_all(
            [
                Metric(
                    country_id=country.id,
                    year=2025,
                    metric_type="safety",
                    value=40.0,
                ),
                Metric(
                    country_id=country.id,
                    year=2026,
                    metric_type="safety",
                    value=65.0,
                ),
            ]
        )
        session.commit()
        monkeypatch.setattr(
            countries_api,
            "get_global_metric_ranks",
            lambda _db, year: {},
        )

        page = countries_api.get_countries(
            page=1,
            limit=20,
            region=None,
            sort_by="name",
            order="asc",
            db=session,
        )
        detail = countries_api.get_country(country.id, db=session)

        assert page.countries[0].metrics["safety"] == 65.0
        assert page.countries[0].metrics_year == 2026
        assert detail.metrics["safety"] == 65.0
        assert detail.metrics_year == 2026
        historical = session.query(Metric).filter(
            Metric.country_id == country.id,
            Metric.year == 2025,
            Metric.metric_type == "safety",
        ).one()
        assert historical.value == 40.0
    finally:
        session.close()


def test_year_importer_is_idempotent_and_preserves_2025_rows():
    session = _session()
    try:
        country = _germany()
        session.add(country)
        session.flush()
        historical = Metric(
            country_id=country.id,
            year=2025,
            metric_type="cost_of_living",
            value=40.0,
            source="historical fixture",
        )
        session.add(historical)
        session.commit()

        data_dir = Path(__file__).resolve().parents[2] / "data"
        merged_2026 = pd.read_csv(data_dir / "merged_all_features_2026.csv")
        capitals_frame = pd.read_csv(data_dir / "capitals.csv")
        capitals = dict(zip(capitals_frame["Country"], capitals_frame["Capital"]))
        populations, languages = load_reference_data(data_dir)
        hdi_values = load_hdi_data(data_dir / "hdi.csv")

        country_count, new_country_count, _ = import_metrics_for_year(
            session,
            2026,
            merged_2026,
            capitals,
            populations,
            languages,
            hdi_values,
        )
        session.commit()

        assert country_count == 88
        assert new_country_count == 87
        assert session.query(Country).count() == 88
        for country_name, code, flag_fragment in (
            ("Kenya", "KE", "KE - Kenia.svg"),
            ("Nigeria", "NG", "NG - Nigeria.svg"),
        ):
            imported_country = session.query(Country).filter(
                Country.name == country_name
            ).one()
            assert imported_country.code == code
            assert imported_country.region == "Africa"
            assert imported_country.flag_url.endswith(flag_fragment)
            assert session.query(Metric).filter(
                Metric.country_id == imported_country.id,
                Metric.year == 2026,
            ).count() > 0

        _, added_again, changed_again = import_metrics_for_year(
            session,
            2026,
            merged_2026,
            capitals,
            populations,
            languages,
            hdi_values,
        )
        session.commit()

        assert added_again == 0
        assert changed_again == 0
        assert historical.value == 40.0
        assert session.query(Metric).filter(
            Metric.country_id == country.id,
            Metric.year == 2025,
            Metric.metric_type == "cost_of_living",
        ).count() == 1
    finally:
        session.close()
