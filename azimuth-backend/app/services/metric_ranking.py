from typing import Dict, Iterable, Optional, Tuple

from sqlalchemy.orm import Session

from app.models.country import Metric


RANKED_METRICS = ("purchasing_power", "hdi")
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


def get_global_metric_ranks(db: Session) -> MetricRanks:
    records = (
        db.query(Metric.country_id, Metric.metric_type, Metric.value, Metric.year)
        .filter(Metric.metric_type.in_(RANKED_METRICS))
        .all()
    )
    return rank_metric_records(records)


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
