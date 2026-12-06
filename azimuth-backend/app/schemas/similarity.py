from typing import Dict, List

from pydantic import BaseModel, Field


class SimilaritySearchRequest(BaseModel):
    reference_country_code: str = Field(pattern=r"^[A-Z]{2}$")
    limit: int = Field(default=5, ge=3, le=5)


class SimilarityCountryIdentity(BaseModel):
    id: int
    name: str
    capital: str
    code: str
    region: str
    flag_url: str


class SimilarityFeatureComparison(BaseModel):
    metric_key: str
    group: str
    reference_value: float
    candidate_value: float
    normalized_difference: float = Field(ge=0.0, le=1.0)


class SimilarCountryResult(BaseModel):
    country: SimilarityCountryIdentity
    similarity_score: float = Field(ge=0.0, le=100.0)
    distance: float = Field(ge=0.0, le=1.0)
    group_distances: Dict[str, float]
    closest_features: List[SimilarityFeatureComparison]
    largest_differences: List[SimilarityFeatureComparison]


class CountrySimilarityResponse(BaseModel):
    reference_country: SimilarityCountryIdentity
    metrics_year: int
    results: List[SimilarCountryResult]
    disclaimer: str
