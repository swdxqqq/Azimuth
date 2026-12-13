from fastapi import APIRouter, Depends, HTTPException, status, Query
from sqlalchemy.orm import Session
from typing import Optional
from app.database import get_db
from app.constants import ACTIVE_METRICS_YEAR
from app.models.country import Country, Metric
from app.models.metrics import EconomicIndicator, NewsArticle
from app.schemas.country import CountryListResponse, CountryDetailResponse, CountryListItem
from app.schemas.similarity import CountrySimilarityResponse, SimilaritySearchRequest
from app.services.metric_ranking import add_country_rank_metadata, get_global_metric_ranks
from app.services.similarity import find_similar_countries

router = APIRouter(prefix="/countries", tags=["Countries"])

METRIC_SORT_KEYS = ("cost_of_living", "safety", "healthcare", "quality_of_life")
SORT_KEYS = ("name",) + METRIC_SORT_KEYS
ORDER_VALUES = ("asc", "desc")


@router.post("/similarity", response_model=CountrySimilarityResponse)
def get_similar_countries(
    request: SimilaritySearchRequest,
    db: Session = Depends(get_db),
):
    return find_similar_countries(
        db=db,
        reference_country_code=request.reference_country_code,
        limit=request.limit,
    )


@router.get("", response_model=CountryListResponse)
def get_countries(
    page: int = Query(default=1, ge=1),
    limit: int = Query(default=20, ge=1, le=100),
    region: Optional[str] = Query(default=None),
    sort_by: Optional[str] = Query(default="name"),
    order: Optional[str] = Query(default="asc"),
    db: Session = Depends(get_db)
):
    query = db.query(Country)

    if sort_by not in SORT_KEYS:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail=f"Unsupported sort_by {sort_by!r}. Allowed values: {list(SORT_KEYS)}",
        )
    if order not in ORDER_VALUES:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            detail=f"Unsupported order {order!r}. Allowed values: {list(ORDER_VALUES)}",
        )

    if region:
        query = query.filter(Country.region == region)
    
    total = query.count()
    
    if sort_by == "name":
        query = query.order_by(
            Country.name.desc() if order == "desc" else Country.name.asc()
        )
    else:
        metric_value = (
            db.query(Metric.value)
            .filter(
                Metric.country_id == Country.id,
                Metric.year == ACTIVE_METRICS_YEAR,
                Metric.metric_type == sort_by,
            )
            .scalar_subquery()
        )
        metric_order = metric_value.desc() if order == "desc" else metric_value.asc()
        query = query.order_by(metric_order.nullslast(), Country.name.asc())
    
    countries = query.offset((page - 1) * limit).limit(limit).all()
    metric_ranks = get_global_metric_ranks(db, year=ACTIVE_METRICS_YEAR)
    country_ids = [country.id for country in countries]
    metrics_by_country = {}
    if country_ids:
        metric_rows = db.query(Metric).filter(
            Metric.country_id.in_(country_ids),
            Metric.year == ACTIVE_METRICS_YEAR,
        ).all()
        for metric in metric_rows:
            metrics_by_country.setdefault(metric.country_id, {})[
                metric.metric_type
            ] = metric.value
    
    result = []
    for country in countries:
        metrics_dict = metrics_by_country.get(country.id, {})
        add_country_rank_metadata(metrics_dict, country.id, metric_ranks)
        
        result.append(CountryListItem(
            id=country.id,
            name=country.name,
            code=country.code,
            capital=country.capital,
            region=country.region,
            flag_url=country.flag_url,
            metrics=metrics_dict,
            metrics_year=ACTIVE_METRICS_YEAR if metrics_dict else None,
        ))
    
    return CountryListResponse(
        countries=result,
        total=total,
        page=page,
        limit=limit
    )


@router.get("/{country_id}", response_model=CountryDetailResponse)
def get_country(country_id: int, db: Session = Depends(get_db)):
    country = db.query(Country).filter(Country.id == country_id).first()
    if not country:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Country not found"
        )
    
    metric_rows = db.query(Metric).filter(
        Metric.country_id == country_id,
        Metric.year == ACTIVE_METRICS_YEAR,
    ).all()
    metrics_dict = {metric.metric_type: metric.value for metric in metric_rows}
    add_country_rank_metadata(
        metrics_dict,
        country_id,
        get_global_metric_ranks(db, year=ACTIVE_METRICS_YEAR),
    )
    
    econ_indicators = db.query(EconomicIndicator).filter(
        EconomicIndicator.country_id == country_id
    ).all()
    
    econ_dict = {}
    for ei in econ_indicators:
        econ_dict[ei.indicator_type] = {
            "value": ei.value,
            "year": ei.year,
            "source": ei.source
        }
    
    news_articles = db.query(NewsArticle).filter(
        NewsArticle.country_id == country_id
    ).order_by(NewsArticle.published_at.desc()).limit(10).all()
    
    news_list = [
        {
            "title": a.title,
            "description": a.description,
            "url": a.url,
            "category": a.category,
            "published_at": a.published_at.isoformat() if a.published_at else None,
            "source": a.source
        }
        for a in news_articles
    ]
    
    return CountryDetailResponse(
        id=country.id,
        name=country.name,
        code=country.code,
        capital=country.capital,
        region=country.region,
        flag_url=country.flag_url,
        latitude=country.latitude,
        longitude=country.longitude,
        population=country.population,
        languages=country.languages,
        timezone=country.timezone,
        metrics=metrics_dict,
        metrics_year=ACTIVE_METRICS_YEAR if metric_rows else None,
        economic_indicators=econ_dict,
        news=news_list
    )
