import csv
from datetime import datetime, timedelta, timezone
from pathlib import Path
from unittest.mock import Mock
from urllib.parse import parse_qs, urlparse

from sqlalchemy import create_engine
from sqlalchemy.orm import Session

from app.clients.currents import CurrentsClient
from app.clients.translator import TranslatorClient
from app.constants import COUNTRY_CODES
from app.database import Base
from app.models.country import Country
from app.models.metrics import NewsArticle
from app.services.news_service import NewsService
from app.services import news_service as news_service_module


def _session():
    engine = create_engine("sqlite://")
    Base.metadata.create_all(engine)
    return Session(engine)


def _germany(session):
    country = Country(
        name="Germany",
        code="DE",
        capital="Berlin",
        region="Europe",
        flag_url="",
        latitude=52.52,
        longitude=13.405,
    )
    session.add(country)
    session.commit()
    return country


def test_currents_uses_iso2_and_can_omit_language_filter():
    client = CurrentsClient("test-key")
    requested_urls = []
    client.get = lambda url, timeout=30: requested_urls.append(url) or {
        "status": "ok",
        "news": [],
    }

    client.get_latest_news(country="DE", language=None)

    params = parse_qs(urlparse(requested_urls[0]).query)
    assert params["country"] == ["DE"]
    assert "language" not in params


def test_currents_does_not_turn_unknown_country_into_global_news():
    client = CurrentsClient("test-key")
    client.get = Mock()

    assert client.get_latest_news(country="Not a country") == []
    client.get.assert_not_called()


def test_currents_keeps_unfiltered_query_only_when_country_is_omitted():
    client = CurrentsClient("test-key")
    requested_urls = []
    client.get = lambda url, timeout=30: requested_urls.append(url) or {
        "status": "ok",
        "news": [],
    }

    client.get_latest_news(country=None)

    params = parse_qs(urlparse(requested_urls[0]).query)
    assert "country" not in params
    assert params["language"] == ["en"]


def test_translator_normalizes_currents_language_codes():
    assert TranslatorClient._source_code("de").startswith("de-")
    assert TranslatorClient._source_code("pt-BR") == "pt-BR"
    assert TranslatorClient._source_code("auto") == "auto"
    assert TranslatorClient._source_code("unknown") == "auto"


def test_seed_country_names_have_currents_country_codes():
    countries_file = (
        Path(__file__).resolve().parents[2] / "data" / "merged_all_features_2025.csv"
    )
    with countries_file.open(encoding="utf-8-sig", newline="") as source:
        country_names = {row["Country"] for row in csv.DictReader(source)}

    assert country_names
    assert country_names.issubset(COUNTRY_CODES)


def test_news_service_translates_before_persisting_and_returns_api_fields():
    session = _session()
    try:
        country = _germany(session)
        published_now = datetime.now(timezone.utc)
        service = NewsService(session)
        service.currents_client = Mock()
        service.currents_client.get_latest_news.return_value = [
            {
                "title": "Nachrichten",
                "description": "Eine Beschreibung",
                "url": "https://example.test/article",
                "language": "de",
                "category": ["world"],
                "published": published_now.isoformat(),
                "source": {"name": "Example"},
            },
            {
                "title": "English headline",
                "description": "English description",
                "url": "https://example.test/english",
                "language": "en",
                "category": "business",
                "published": (published_now - timedelta(days=1)).isoformat(),
                "source": "English Source",
            },
        ]
        service.translator = Mock()
        service.translator.translate.side_effect = [
            "News",
            "A description",
        ]

        articles = service.get_country_news("Germany", limit=1)

        service.currents_client.get_latest_news.assert_called_once_with(
            country=country.code,
            language=None,
            page_size=20,
        )
        assert service.translator.translate.call_count == 2
        assert articles is not None
        assert articles[0]["title"] == "News"
        assert articles[0]["description"] == "A description"
        assert set(articles[0]) == {
            "title",
            "description",
            "url",
            "category",
            "published_at",
            "source",
        }

        cached = service.get_country_news("Germany", limit=10)
        assert cached is not None
        assert cached[0]["title"] == "News"
        service.currents_client.get_latest_news.assert_called_once()
    finally:
        session.close()


def test_news_service_uses_configured_cache_ttl(monkeypatch):
    session = _session()
    try:
        monkeypatch.setattr(news_service_module.settings, "CACHE_TTL_NEWS", 12 * 60 * 60)
        country = _germany(session)
        article = NewsArticle(
            country_id=country.id,
            title="Cached headline",
            url="https://example.test/cached",
            published_at=datetime.now(timezone.utc) - timedelta(hours=8),
        )
        country.news_cache_fetched_at = datetime.now(timezone.utc)
        session.add(article)
        session.commit()

        service = NewsService(session)
        service.currents_client = Mock()
        service.currents_client.get_latest_news.return_value = []

        cached = service.get_country_news("Germany")
        assert cached is not None
        assert cached[0]["title"] == "Cached headline"
        service.currents_client.get_latest_news.assert_not_called()

        country.news_cache_fetched_at = datetime.now(timezone.utc) - timedelta(hours=13)
        session.commit()
        assert service.get_country_news("Germany") is None
        service.currents_client.get_latest_news.assert_called_once()
    finally:
        session.close()


def test_empty_news_response_is_cached_for_configured_ttl(monkeypatch):
    session = _session()
    try:
        monkeypatch.setattr(news_service_module.settings, "CACHE_TTL_NEWS", 12 * 60 * 60)
        country = _germany(session)
        service = NewsService(session)
        service.currents_client = Mock()
        service.currents_client.get_latest_news.return_value = []

        assert service.get_country_news("Germany") is None
        assert country.news_cache_fetched_at is not None
        service.currents_client.get_latest_news.assert_called_once()

        assert service.get_country_news("Germany") is None
        service.currents_client.get_latest_news.assert_called_once()
    finally:
        session.close()


def test_news_service_returns_none_for_unknown_country_without_fetching():
    session = _session()
    try:
        service = NewsService(session)
        service.currents_client = Mock()

        assert service.get_country_news("Unknown") is None
        service.currents_client.get_latest_news.assert_not_called()
    finally:
        session.close()
