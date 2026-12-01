"""Currents API client — news articles by country.
Docs: https://currentsapi.services/en/docs
Free: 250 req/day, 20 articles, 7 days history.
"""

from typing import Dict, List, Optional
from urllib.parse import urlencode
from .base import HttpClient
from ..constants import COUNTRY_CODES


class CurrentsClient(HttpClient):
    BASE_URL = "https://api.currentsapi.services/v1"

    def __init__(self, api_key: str):
        super().__init__(cache_ttl=3600)
        self.api_key = api_key

    def _fetch(self, endpoint: str, params: Optional[Dict] = None) -> Optional[Dict]:
        params = {**(params or {}), 'apiKey': self.api_key}
        return self.get(f"{self.BASE_URL}{endpoint}?{urlencode(params)}")

    def _articles(self, endpoint: str, params: Optional[Dict] = None) -> Optional[List[Dict]]:
        result = self._fetch(endpoint, params)
        if result is not None and result.get('status') == 'ok':
            return result.get('news', [])
        return None

    @staticmethod
    def _country_code(country: str) -> Optional[str]:
        code = COUNTRY_CODES.get(country)
        if code:
            return code
        if len(country) == 2 and country.isalpha():
            return country.upper()
        return None

    def get_latest_news(
        self,
        country: Optional[str] = None,
        language: Optional[str] = "en",
        category: Optional[str] = None,
        page_size: int = 20
    ) -> Optional[List[Dict]]:
        params = {'page_size': min(page_size, 20)}
        if language:
            params['language'] = language
        if country:
            code = self._country_code(country)
            if not code:
                return []
            params['country'] = code
        if category:
            params['category'] = category
        return self._articles("/latest-news", params)

    def search_news(
        self,
        query: str,
        country: Optional[str] = None,
        language: str = "en",
        page_size: int = 20
    ) -> Optional[List[Dict]]:
        params = {'query': query, 'language': language, 'page_size': min(page_size, 20)}
        if country:
            code = self._country_code(country)
            if not code:
                return []
            params['country'] = code
        return self._articles("/search", params)

    def get_country_news_score(self, country: str, language: str = "en") -> Dict:
        articles = self.get_latest_news(country=country, language=language)
        if not articles:
            return {'country': country, 'article_count': 0, 'categories': [], 'score': 50.0}

        cats = {}
        for a in articles:
            for c in a.get('category', []):
                cats[c] = cats.get(c, 0) + 1
        top = sorted(cats, key=cats.get, reverse=True)[:3]

        return {
            'country': country,
            'article_count': len(articles),
            'categories': top,
            'score': min(len(articles) / 20, 1.0) * 100
        }
