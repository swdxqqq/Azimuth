from __future__ import annotations

from dataclasses import dataclass
from functools import lru_cache
from math import isfinite
from pathlib import Path
from typing import Dict, List, Tuple

import numpy as np
import pandas as pd
from fastapi import HTTPException, status
from sqlalchemy.orm import Session

from app.constants import ACTIVE_METRICS_YEAR, COUNTRY_CODES
from app.models.country import Country
from app.schemas.similarity import (
    CountrySimilarityResponse,
    SimilarCountryResult,
    SimilarityCountryIdentity,
    SimilarityFeatureComparison,
)


# Curated objective features. Visa score is deliberately excluded: its source
# appears to measure passport mobility, not access to a destination for a
# particular user's nationality.
SIMILARITY_FEATURE_GROUPS: Dict[str, Tuple[str, ...]] = {
    "economy": (
        "cost_of_living",
        "rent_index",
        "purchasing_power",
        "property_price_to_income",
    ),
    "living_conditions": ("safety", "healthcare", "cleanliness"),
    "climate": ("climate", "climate_avg_temp", "climate_seasonality"),
    "infrastructure": ("internet_speed", "traffic"),
}
SIMILARITY_FEATURE_COLUMNS: Dict[str, str] = {
    "cost_of_living": "Cost of Living Index",
    "rent_index": "Rent Index",
    "purchasing_power": "Local Purchasing Power Index",
    "property_price_to_income": "Price To Income Ratio",
    "safety": "Safety Index",
    "healthcare": "Health Care Index",
    "cleanliness": "Pollution Index",
    "climate": "climate_comfort_score",
    "climate_avg_temp": "climate_avg_temp",
    "climate_seasonality": "climate_seasonality",
    "internet_speed": "internet_speed_mbps",
    "traffic": "Traffic Index",
}
SIMILARITY_FEATURES = tuple(SIMILARITY_FEATURE_COLUMNS)
LOWER_QUANTILE = 0.05
UPPER_QUANTILE = 0.95
EXPLANATION_FEATURE_COUNT = 2
SIMILARITY_DISCLAIMER = (
    "Similarity describes country profiles across selected metrics; it is not "
    "a relocation-suitability or recommendation score."
)
DATA_DIRECTORY = Path(__file__).resolve().parents[2] / "data"


@dataclass(frozen=True)
class _CountryProfile:
    code: str
    name: str
    values: Dict[str, float]


def _read_similarity_profiles(year: int) -> Tuple[_CountryProfile, ...]:
    path = DATA_DIRECTORY / f"merged_all_features_{year}.csv"
    if not path.is_file():
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail=f"Similarity data for {year} is unavailable",
        )

    frame = pd.read_csv(path)
    required_columns = {"Country", "Year", *SIMILARITY_FEATURE_COLUMNS.values()}
    missing_columns = required_columns.difference(frame.columns)
    if missing_columns:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail=f"Similarity source is missing required columns: {sorted(missing_columns)}",
        )

    frame = frame.loc[frame["Year"] == year]
    profiles: List[_CountryProfile] = []
    seen_codes = set()
    for row in frame.to_dict(orient="records"):
        country_name = str(row["Country"])
        code = COUNTRY_CODES.get(country_name)
        if code is None:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail=f"Similarity source contains an unmapped country: {country_name}",
            )
        if code in seen_codes:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail=f"Similarity source has duplicate country code: {code}",
            )
        seen_codes.add(code)

        values = {
            metric_key: float(row[column])
            for metric_key, column in SIMILARITY_FEATURE_COLUMNS.items()
        }
        if not all(isfinite(value) for value in values.values()):
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail=f"Similarity source has incomplete data for {country_name}",
            )
        profiles.append(
            _CountryProfile(code=code, name=country_name, values=values)
        )

    if not profiles:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail=f"Similarity source contains no countries for {year}",
        )
    return tuple(sorted(profiles, key=lambda profile: profile.code))


@lru_cache(maxsize=2)
def _load_similarity_profiles(year: int) -> Tuple[_CountryProfile, ...]:
    return _read_similarity_profiles(year)


def _identity(country: Country) -> SimilarityCountryIdentity:
    return SimilarityCountryIdentity(
        id=country.id,
        name=country.name,
        capital=country.capital,
        code=country.code,
        region=country.region,
        flag_url=country.flag_url,
    )


def _robust_scale(
    profiles: Tuple[_CountryProfile, ...],
) -> Dict[str, Dict[str, float]]:
    scaled_by_code: Dict[str, Dict[str, float]] = {
        profile.code: {} for profile in profiles
    }

    for feature in SIMILARITY_FEATURES:
        values = np.asarray([profile.values[feature] for profile in profiles], dtype=float)
        lower = float(np.quantile(values, LOWER_QUANTILE))
        upper = float(np.quantile(values, UPPER_QUANTILE))
        span = upper - lower

        for profile in profiles:
            if span <= 0.0:
                scaled_value = 0.0
            else:
                scaled_value = (profile.values[feature] - lower) / span
                scaled_value = min(1.0, max(0.0, scaled_value))
            scaled_by_code[profile.code][feature] = scaled_value

    return scaled_by_code


def find_similar_countries(
    db: Session,
    reference_country_code: str,
    limit: int = 5,
) -> CountrySimilarityResponse:
    """Rank countries by robust, group-balanced distance, not suitability."""
    code = reference_country_code.strip().upper()
    if len(code) != 2 or not code.isalpha():
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="reference_country_code must be a two-letter country code",
        )
    if limit < 3 or limit > 5:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="limit must be between 3 and 5",
        )

    reference_country = (
        db.query(Country).filter(Country.code == code).first()
    )
    if reference_country is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Reference country not found",
        )

    profiles = _load_similarity_profiles(ACTIVE_METRICS_YEAR)
    profile_by_code = {profile.code: profile for profile in profiles}
    reference_profile = profile_by_code.get(code)
    if reference_profile is None:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail="Reference country has no complete Similarity profile",
        )

    countries_by_code = {
        country.code: country
        for country in db.query(Country).order_by(Country.code.asc()).all()
    }
    candidates = [
        profile
        for profile in profiles
        if profile.code != code and profile.code in countries_by_code
    ]
    if not candidates:
        return CountrySimilarityResponse(
            reference_country=_identity(reference_country),
            metrics_year=ACTIVE_METRICS_YEAR,
            results=[],
            disclaimer=SIMILARITY_DISCLAIMER,
        )

    scaled = _robust_scale(profiles)
    reference_scaled = scaled[code]
    feature_to_group = {
        feature: group
        for group, features in SIMILARITY_FEATURE_GROUPS.items()
        for feature in features
    }
    group_weight = 1.0 / len(SIMILARITY_FEATURE_GROUPS)
    ranked = []

    for candidate in candidates:
        differences = {
            feature: abs(
                reference_scaled[feature] - scaled[candidate.code][feature]
            )
            for feature in SIMILARITY_FEATURES
        }
        group_distances = {
            group: sum(differences[feature] for feature in features) / len(features)
            for group, features in SIMILARITY_FEATURE_GROUPS.items()
        }
        distance = sum(group_distances.values()) * group_weight
        ranked.append((distance, candidate.code, candidate, group_distances, differences))

    ranked.sort(key=lambda result: (result[0], result[1]))
    results: List[SimilarCountryResult] = []
    for distance, _, candidate, group_distances, differences in ranked[:limit]:
        closest_features = sorted(
            SIMILARITY_FEATURES,
            key=lambda feature: (differences[feature], feature),
        )[:EXPLANATION_FEATURE_COUNT]
        largest_differences = sorted(
            SIMILARITY_FEATURES,
            key=lambda feature: (-differences[feature], feature),
        )[:EXPLANATION_FEATURE_COUNT]

        def explain(features: List[str]) -> List[SimilarityFeatureComparison]:
            return [
                SimilarityFeatureComparison(
                    metric_key=feature,
                    group=feature_to_group[feature],
                    reference_value=reference_profile.values[feature],
                    candidate_value=candidate.values[feature],
                    normalized_difference=round(differences[feature], 4),
                )
                for feature in features
            ]

        results.append(
            SimilarCountryResult(
                country=_identity(countries_by_code[candidate.code]),
                similarity_score=round((1.0 - distance) * 100.0, 1),
                distance=round(distance, 4),
                group_distances={
                    group: round(value, 4)
                    for group, value in group_distances.items()
                },
                closest_features=explain(closest_features),
                largest_differences=explain(largest_differences),
            )
        )

    return CountrySimilarityResponse(
        reference_country=_identity(reference_country),
        metrics_year=ACTIVE_METRICS_YEAR,
        results=results,
        disclaimer=SIMILARITY_DISCLAIMER,
    )
