from pydantic import BaseModel, Field, field_validator, model_validator
from typing import List, Optional, Dict, Any
from datetime import datetime
from app.recsys.config import CRITERIA, canonical_metric_key


class Preference(BaseModel):
    metric: str
    priority: int = Field(..., ge=1, le=10)
    enabled: bool = True

    @field_validator("metric")
    @classmethod
    def validate_metric(cls, metric: str) -> str:
        metric = canonical_metric_key(metric)
        if metric not in CRITERIA:
            raise ValueError(f"Unsupported recommendation metric: {metric}")
        return metric


class TemperaturePreference(BaseModel):
    target: float
    enabled: bool = True


class RecommendationRequest(BaseModel):
    preferences: List[Preference] = Field(..., min_length=1)
    temperature_preference: Optional[TemperaturePreference] = None
    top_n: int = Field(default=10, ge=1, le=50)

    @model_validator(mode="after")
    def require_an_enabled_criterion(self):
        if not any(preference.enabled for preference in self.preferences):
            raise ValueError("At least one criterion must be enabled")
        return self


class RecommendationCriterionExplanation(BaseModel):
    metric_key: str
    group: str
    raw_value: float
    normalized_score: float
    priority: int
    weight: float
    direction: str
    weighted_log_contribution: float


class RecommendationExplanation(BaseModel):
    criteria: List[RecommendationCriterionExplanation]
    temperature: Optional[Dict[str, Any]] = None
    summary: str


class RecommendationItem(BaseModel):
    country_id: int
    name: str
    score: float
    breakdown: Dict[str, float]
    confidence: float
    explanation: Optional[RecommendationExplanation] = None


class RecommendationResponse(BaseModel):
    recommendations: List[RecommendationItem]
    algorithm: str = "geometric_mean"
    parameters: dict = {
        "gamma": 1.3,
        "epsilon": 0.02,
        "lambda": 0.08
    }
