import pytest
from fastapi import HTTPException
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker

from app.database import Base
from app.models.country import Country
from app.services.similarity import find_similar_countries


def _session():
    engine = create_engine("sqlite://")
    Base.metadata.create_all(engine)
    session = sessionmaker(bind=engine)()
    return engine, session


def _add_country(db, name: str, code: str) -> Country:
    country = Country(
        name=name,
        code=code,
        capital=f"{name} Capital",
        region="Test Region",
        flag_url=f"https://example.test/flags/{code.lower()}.png",
        latitude=0.0,
        longitude=0.0,
    )
    db.add(country)
    db.flush()
    return country


def test_similarity_returns_ranked_explainable_results():
    engine, db = _session()
    try:
        _add_country(db, "United States", "US")
        _add_country(db, "Canada", "CA")
        _add_country(db, "Australia", "AU")
        _add_country(db, "France", "FR")
        _add_country(db, "Costa Rica", "CR")
        db.commit()

        response = find_similar_countries(db, "US", limit=5)

        assert response.reference_country.code == "US"
        assert response.metrics_year == 2026
        assert 3 <= len(response.results) <= 5
        assert all(result.country.code != "US" for result in response.results)
        assert [result.distance for result in response.results] == sorted(
            result.distance for result in response.results
        )
        assert all(
            result.similarity_score == pytest.approx(round((1 - result.distance) * 100, 1))
            for result in response.results
        )
        assert set(response.results[0].group_distances) == {
            "economy",
            "living_conditions",
            "climate",
            "infrastructure",
        }
        assert len(response.results[0].closest_features) == 2
        assert len(response.results[0].largest_differences) == 2
        assert response.disclaimer
    finally:
        db.close()
        engine.dispose()


def test_similarity_uses_known_country_metadata_for_reference():
    engine, db = _session()
    try:
        source = _add_country(db, "United States", "US")
        _add_country(db, "Canada", "CA")
        db.commit()

        response = find_similar_countries(db, "US", limit=3)

        assert response.reference_country.id == source.id
        assert response.reference_country.name == "United States"
        assert response.results[0].country.name == "Canada"
    finally:
        db.close()
        engine.dispose()


def test_similarity_rejects_unknown_or_unsupported_reference():
    engine, db = _session()
    try:
        _add_country(db, "Unknown Country", "ZZ")
        db.commit()

        with pytest.raises(HTTPException) as missing:
            find_similar_countries(db, "XX", limit=5)
        assert missing.value.status_code == 404

        with pytest.raises(HTTPException) as unsupported:
            find_similar_countries(db, "ZZ", limit=5)
        assert unsupported.value.status_code == 422
    finally:
        db.close()
        engine.dispose()


@pytest.mark.parametrize("limit", [0, 2, 6])
def test_similarity_rejects_limit_outside_three_to_five(limit: int):
    engine, db = _session()
    try:
        with pytest.raises(HTTPException) as error:
            find_similar_countries(db, "US", limit=limit)
        assert error.value.status_code == 422
    finally:
        db.close()
        engine.dispose()
