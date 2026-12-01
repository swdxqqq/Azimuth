from typing import List, Optional
from datetime import datetime, timedelta, timezone
from sqlalchemy.orm import Session
from app.models.metrics import NewsArticle
from app.models.country import Country
from app.clients.currents import CurrentsClient
from app.clients.translator import TranslatorClient
from app.config import settings


class NewsService:
    def __init__(self, db: Session):
        self.db = db
        self.currents_client = CurrentsClient(settings.CURRENTS_API_KEY)
        self.translator = TranslatorClient()

    def get_country_news(self, country_name: str, limit: int = 10) -> Optional[List[dict]]:
        country = self.db.query(Country).filter(Country.name == country_name).first()
        if not country:
            return None

        cached = self._get_from_cache(country.id)
        if cached is not None:
            return cached[:limit] if cached else None

        api_data = self.currents_client.get_latest_news(
            country=country.code,
            language=None,
            page_size=20
        )
        if api_data is None:
            return None

        self._save_to_cache(country.id, api_data)
        country.news_cache_fetched_at = datetime.now(timezone.utc)
        self.db.commit()
        
        cached = self._get_from_cache(country.id)
        return cached[:limit] if cached else None

    def _get_from_cache(self, country_id: int) -> Optional[List[dict]]:
        country = self.db.query(Country).filter(Country.id == country_id).first()
        if not country or country.news_cache_fetched_at is None:
            return None

        cached_at = country.news_cache_fetched_at
        if cached_at.tzinfo is None:
            cached_at = cached_at.replace(tzinfo=timezone.utc)
        now = datetime.now(timezone.utc)
        if now - cached_at > timedelta(seconds=settings.CACHE_TTL_NEWS):
            return None

        articles = self.db.query(NewsArticle).filter(
            NewsArticle.country_id == country_id
        ).order_by(NewsArticle.published_at.desc()).all()

        if not articles:
            return []

        return [
            {
                "title": a.title,
                "description": a.description,
                "url": a.url,
                "category": a.category,
                "published_at": a.published_at.isoformat() if a.published_at else None,
                "source": a.source
            }
            for a in articles
        ]

    def _save_to_cache(self, country_id: int, articles: List[dict]):
        self.db.query(NewsArticle).filter(
            NewsArticle.country_id == country_id
        ).delete()

        for article in articles:
            title = str(article.get("title") or "").strip()
            description = article.get("description")
            source_language = str(article.get("language") or "auto").strip()
            if source_language.casefold().split("-", maxsplit=1)[0] != "en":
                title = self.translator.translate(title, source_language) or title
                if description:
                    description = (
                        self.translator.translate(str(description), source_language)
                        or description
                    )

            published_str = article.get("published", "")
            try:
                published_at = datetime.fromisoformat(published_str.replace("Z", "+00:00"))
            except (ValueError, AttributeError):
                published_at = datetime.now(timezone.utc)
            if published_at.tzinfo is None:
                published_at = published_at.replace(tzinfo=timezone.utc)

            categories = article.get("category", [])
            category = categories[0] if isinstance(categories, list) and categories else (
                categories if isinstance(categories, str) else None
            )
            source = article.get("source")
            if isinstance(source, dict):
                source = source.get("name")

            self.db.add(NewsArticle(
                country_id=country_id,
                title=title[:500],
                description=description,
                url=str(article.get("url") or "")[:1000],
                language=source_language[:10] or None,
                category=str(category)[:50] if category else None,
                published_at=published_at,
                source=str(source)[:200] if source else None
            ))
