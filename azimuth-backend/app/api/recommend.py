from fastapi import APIRouter, Depends
from sqlalchemy.orm import Session
from app.constants import ACTIVE_METRICS_YEAR
from app.database import get_db
from app.models.country import Country
from app.schemas.recommend import RecommendationRequest, RecommendationResponse, RecommendationItem
from app.services.recsys_adapter import RecSysAdapter

router = APIRouter(prefix="/recommend", tags=["Recommendations"])


@router.post("", response_model=RecommendationResponse)
def get_recommendations(request: RecommendationRequest, db: Session = Depends(get_db)):
    adapter = RecSysAdapter(db, year=ACTIVE_METRICS_YEAR)

    temp_pref = None
    if request.temperature_preference:
        temp_pref = {
            "enabled": request.temperature_preference.enabled,
            "target_temp": request.temperature_preference.target
        }

    preferences = [p.dict() for p in request.preferences]

    results = adapter.recommend(preferences, temp_pref, request.top_n)

    # Get country IDs mapping
    countries = db.query(Country).all()
    country_id_map = {c.name: c.id for c in countries}

    recommendations = []
    for _, row in results.iterrows():
        country_name = row["Country"]
        country_id = country_id_map.get(country_name, 0)
        criteria = row.get("Explanations", [])
        breakdown = {
            criterion["metric_key"]: criterion["normalized_score"]
            for criterion in criteria
        }
        temperature = None
        if request.temperature_preference and request.temperature_preference.enabled:
            temperature = {
                "target": request.temperature_preference.target,
                "fit": float(row.get("Temperature_Fit", 1.0)),
                "weight": 0.08,
            }

        recommendations.append(RecommendationItem(
            country_id=country_id,
            name=country_name,
            score=float(row["Final_Score"]),
            breakdown=breakdown,
            confidence=float(row.get("Confidence", 1.0)),
            explanation={
                "criteria": criteria,
                "temperature": temperature,
                "summary": "Calculated from the enabled priorities and their weights.",
            },
        ))

    return RecommendationResponse(
        recommendations=recommendations,
        algorithm="geometric_mean",
        parameters={"gamma": 1.3, "epsilon": 0.02, "lambda": 0.08}
    )
