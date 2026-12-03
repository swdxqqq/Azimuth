from pathlib import Path
from typing import Dict, List
import pandas as pd
from sqlalchemy.orm import Session
from app.constants import ACTIVE_METRICS_YEAR
from app.models.country import Country, Metric
from app.recsys.config import (
    TEMPERATURE_COLUMN,
    canonical_metric_key,
    UserPreference,
    TemperaturePreference,
)
from app.recsys.engine import RecSysEngine


class RecSysAdapter:
    def __init__(self, db: Session, year: int = ACTIVE_METRICS_YEAR):
        self.db = db
        self.year = year

    def _load_data_from_db(self) -> pd.DataFrame:
        countries = self.db.query(Country).all()
        data = []

        for country in countries:
            metrics = self.db.query(Metric).filter(
                Metric.country_id == country.id,
                Metric.year == self.year
            ).all()

            if not metrics:
                continue

            row = {"Country": country.name}
            for metric in metrics:
                row[canonical_metric_key(metric.metric_type)] = metric.value
            data.append(row)

        data_frame = pd.DataFrame(data)
        if not data_frame.empty:
            source_path = (
                Path(__file__).resolve().parents[2]
                / "data"
                / f"merged_all_features_{self.year}.csv"
            )
            if source_path.exists():
                temperature_data = pd.read_csv(
                    source_path,
                    usecols=["Country", TEMPERATURE_COLUMN]
                )
                temperature_by_country = temperature_data.set_index("Country")[TEMPERATURE_COLUMN]
                if TEMPERATURE_COLUMN not in data_frame.columns:
                    data_frame.loc[:, TEMPERATURE_COLUMN] = data_frame["Country"].map(
                        temperature_by_country
                    )
                else:
                    missing_temperature = data_frame[TEMPERATURE_COLUMN].isna()
                    data_frame.loc[missing_temperature, TEMPERATURE_COLUMN] = (
                        data_frame.loc[missing_temperature, "Country"].map(temperature_by_country)
                    )
        return data_frame

    def recommend(
        self,
        preferences: List[Dict],
        temperature_pref: Dict = None,
        top_n: int = 10
    ) -> pd.DataFrame:
        user_prefs = {}
        for pref in preferences:
            user_prefs[pref["metric"]] = UserPreference(
                priority=pref["priority"],
                enabled=pref["enabled"]
            )

        temp_pref = None
        if temperature_pref:
            temp_pref = TemperaturePreference(
                enabled=temperature_pref.get("enabled", False),
                target_temp=temperature_pref.get("target_temp", 20)
            )

        engine = RecSysEngine(year=self.year)
        engine._raw_df = self._load_data_from_db()

        return engine.recommend(user_prefs, temp_pref, top_n)
