from dataclasses import dataclass
from enum import Enum
from typing import Dict, Optional
from app.constants import METRICS_MAPPING


class CriterionDirection(Enum):
    LOWER_IS_BETTER = "lower"
    HIGHER_IS_BETTER = "higher"


@dataclass(frozen=True)
class Criterion:
    name: str
    source_column: str
    direction: CriterionDirection
    group: str


@dataclass
class UserPreference:
    priority: int = 5
    enabled: bool = True
    reliability: float = 1.0


@dataclass
class TemperaturePreference:
    enabled: bool = False
    target_temp: float = 20.0


@dataclass(frozen=True)
class EngineConfig:
    priority_exponent: float = 1.3
    epsilon: float = 0.02
    temperature_weight: float = 0.08
    temperature_tolerance: float = 2.0
    temperature_scale: float = 5.0


CRITERIA: Dict[str, Criterion] = {
    "crime": Criterion(
        name="Crime Index",
        source_column=METRICS_MAPPING["crime"],
        direction=CriterionDirection.LOWER_IS_BETTER,
        group="Safety & Health"
    ),
    "safety": Criterion(
        name="Safety Index",
        source_column=METRICS_MAPPING["safety"],
        direction=CriterionDirection.HIGHER_IS_BETTER,
        group="Safety & Health"
    ),
    "healthcare": Criterion(
        name="Health Care Index",
        source_column=METRICS_MAPPING["healthcare"],
        direction=CriterionDirection.HIGHER_IS_BETTER,
        group="Safety & Health"
    ),
    "cleanliness": Criterion(
        name="Cleanliness",
        source_column=METRICS_MAPPING["cleanliness"],
        # Source values are the Pollution Index: lower values mean cleaner conditions.
        direction=CriterionDirection.LOWER_IS_BETTER,
        group="Safety & Health"
    ),
    "cost_of_living": Criterion(
        name="Cost of Living Index",
        source_column=METRICS_MAPPING["cost_of_living"],
        direction=CriterionDirection.LOWER_IS_BETTER,
        group="Cost & Economy"
    ),
    "rent_index": Criterion(
        name="Rent Index",
        source_column=METRICS_MAPPING["rent_index"],
        direction=CriterionDirection.LOWER_IS_BETTER,
        group="Cost & Economy"
    ),
    "purchasing_power": Criterion(
        name="Local Purchasing Power Index",
        source_column=METRICS_MAPPING["purchasing_power"],
        direction=CriterionDirection.HIGHER_IS_BETTER,
        group="Cost & Economy"
    ),
    "property_price_to_income": Criterion(
        name="Price to Income Ratio",
        source_column=METRICS_MAPPING["property_price_to_income"],
        direction=CriterionDirection.LOWER_IS_BETTER,
        group="Cost & Economy"
    ),
    "climate": Criterion(
        name="Climate Comfort Score",
        source_column=METRICS_MAPPING["climate"],
        direction=CriterionDirection.HIGHER_IS_BETTER,
        group="Climate"
    ),
    "internet_speed": Criterion(
        name="Internet Speed",
        source_column=METRICS_MAPPING["internet_speed"],
        direction=CriterionDirection.HIGHER_IS_BETTER,
        group="Digital & Infrastructure"
    ),
    "traffic": Criterion(
        name="Traffic Index",
        source_column=METRICS_MAPPING["traffic"],
        direction=CriterionDirection.LOWER_IS_BETTER,
        group="Digital & Infrastructure"
    ),
    "visa_score": Criterion(
        name="Visa Score",
        source_column=METRICS_MAPPING["visa_score"],
        direction=CriterionDirection.HIGHER_IS_BETTER,
        group="Visa & Accessibility"
    ),
}

LEGACY_METRIC_TYPE_ALIASES: Dict[str, str] = {
    "rent": "rent_index",
    "Rent Index": "rent_index",
    "pollution": "cleanliness",
    "Pollution Index": "cleanliness",
}


def canonical_metric_key(metric_type: str) -> str:
    """Return the stable CRITERIA key for a stored or legacy metric identifier."""
    return LEGACY_METRIC_TYPE_ALIASES.get(metric_type, metric_type)


TEMPERATURE_COLUMN = "climate_avg_temp"
