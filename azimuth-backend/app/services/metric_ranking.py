from pathlib import Path
from typing import Callable, Dict, Iterable, Optional, Tuple

import pandas as pd
from sqlalchemy.orm import Session

from app.constants import ACTIVE_METRICS_YEAR
from app.models.country import Country
from app.services.country_reference import _country_key, _hdi_key, load_hdi_data


RANKED_METRICS = ("purchasing_power", "hdi")
RANK_DATA_YEAR = ACTIVE_METRICS_YEAR
MetricRanks = Dict[str, Dict[int, Tuple[int, int]]]


def rank_metric_records(
    records: Iterable[Tuple[int, str, Optional[float], int]],
) -> MetricRanks:
    """Rank each country's latest available value across all database countries."""
    latest: Dict[str, Dict[int, Tuple[int, float]]] = {
        metric: {} for metric in RANKED_METRICS
    }
    for country_id, metric_type, value, year in records:
        if metric_type not in latest or value is None:
            continue
        current = latest[metric_type].get(country_id)
        if current is None or year > current[0]:
            latest[metric_type][country_id] = (year, float(value))

    ranks: MetricRanks = {}
    for metric_type, country_values in latest.items():
        ordered = sorted(
            country_values.items(),
            key=lambda item: (-item[1][1], item[0]),
        )
        total = len(ordered)
        metric_ranks: Dict[int, Tuple[int, int]] = {}
        previous_value: Optional[float] = None
        previous_rank = 0
        for position, (country_id, (_, value)) in enumerate(ordered, start=1):
            rank = previous_rank if value == previous_value else position
            metric_ranks[country_id] = (rank, total)
            previous_value = value
            previous_rank = rank
        ranks[metric_type] = metric_ranks
    return ranks


def get_global_metric_ranks(
    db: Session,
    year: int = ACTIVE_METRICS_YEAR,
) -> MetricRanks:
    countries = db.query(Country.id, Country.name).all()
    return load_global_metric_ranks(
        Path(__file__).resolve().parents[2] / "data",
        countries,
        year=year,
    )


def load_global_metric_ranks(
    data_dir: Path,
    countries: Iterable[Tuple[int, str]],
    year: int = ACTIVE_METRICS_YEAR,
) -> MetricRanks:
    """Use full source files, not the current app page or a partial DB import."""
    purchasing_power_file = data_dir / "cost-of-living_country.csv"
    frame = pd.read_csv(purchasing_power_file)
    required = {"Country", "Year", "Local Purchasing Power Index"}
    if not required.issubset(frame.columns):
        raise ValueError("Cost-of-living source is missing ranking columns")
    frame = frame[frame["Year"] == year]
    purchasing_values = (
        frame.groupby("Country", as_index=False)["Local Purchasing Power Index"]
        .mean()
        .itertuples(index=False, name=None)
    )
    purchasing_ranks = rank_named_values(purchasing_values, _country_key)

    hdi_values = load_hdi_data(data_dir / "hdi.csv")
    hdi_ranks = rank_named_values(hdi_values.items(), lambda country: country)

    result: MetricRanks = {"purchasing_power": {}, "hdi": {}}
    for country_id, country_name in countries:
        purchasing_rank = purchasing_ranks.get(_country_key(country_name))
        if purchasing_rank is not None:
            result["purchasing_power"][country_id] = purchasing_rank
        hdi_rank = hdi_ranks.get(_hdi_key(country_name))
        if hdi_rank is not None:
            result["hdi"][country_id] = hdi_rank
    return result


def rank_named_values(
    values: Iterable[Tuple[str, Optional[float]]],
    normalize_name: Callable[[str], str],
) -> Dict[str, Tuple[int, int]]:
    normalized_values = [
        (normalize_name(name), float(value))
        for name, value in values
        if name and value is not None and pd.notna(value)
    ]
    ordered = sorted(normalized_values, key=lambda item: (-item[1], item[0]))
    total = len(ordered)
    ranks: Dict[str, Tuple[int, int]] = {}
    previous_value: Optional[float] = None
    previous_rank = 0
    for position, (name, value) in enumerate(ordered, start=1):
        rank = previous_rank if value == previous_value else position
        ranks[name] = (rank, total)
        previous_value = value
        previous_rank = rank
    return ranks


def hdi_category(value: Optional[float]) -> Optional[str]:
    if value is None:
        return None
    if value >= 0.8:
        return "Very high"
    if value >= 0.7:
        return "High"
    if value >= 0.55:
        return "Medium"
    return "Low"


def add_country_rank_metadata(
    metrics: dict,
    country_id: int,
    ranks: MetricRanks,
) -> None:
    for metric_type in RANKED_METRICS:
        if metrics.get(metric_type) is None:
            continue
        rank_info = ranks.get(metric_type, {}).get(country_id)
        if rank_info is not None:
            rank, total = rank_info
            metrics[f"{metric_type}_rank"] = rank
            metrics[f"{metric_type}_rank_total"] = total
    if metrics.get("hdi") is not None:
        metrics["hdi_category"] = hdi_category(float(metrics["hdi"]))
