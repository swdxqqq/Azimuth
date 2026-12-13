from pathlib import Path

import pandas as pd
from sqlalchemy.orm import Session
from app.database import engine, SessionLocal, Base
from app.models.country import Country, Metric
from app.models.user import User, UserPreference, FavoriteCountry
from app.models.metrics import EconomicIndicator, NewsArticle
from app.constants import (
    ACTIVE_METRICS_YEAR,
    COUNTRY_CODES,
    METRICS_MAPPING,
    REGIONS,
)
from app.services.country_reference import (
    get_country_reference,
    get_hdi_value,
    load_hdi_data,
    load_reference_data,
)
from app.services.country_metrics import QUALITY_OF_LIFE_SOURCE, calculate_quality_of_life
from app.data_collection.capital_coordinates import CAPITAL_COORDINATES

FLAG_ASSETS_DIR = Path(__file__).resolve().parent / "assets" / "flags"
FLAG_ASSET_FILENAMES = {
    asset.name
    for asset in FLAG_ASSETS_DIR.iterdir()
    if asset.is_file() and asset.suffix.lower() == ".svg"
}
FLAG_ASSET_OVERRIDES = {
    "United Kingdom": "GB-UKM - United Kingdom.svg",
}
CLIMATE_SCORE_SOURCE = "Open-Meteo Archive 2020-2024 temperature comfort"
FINANCIAL_METRICS_SOURCE = "numbeo"
HDI_SOURCE = "UNDP Human Development Index"


def get_flag_url(code: str, country_name: str) -> str:
    filename = FLAG_ASSET_OVERRIDES.get(
        country_name,
        f"{code} - {country_name}.svg",
    )
    if filename not in FLAG_ASSET_FILENAMES:
        matches = sorted(
            asset_name
            for asset_name in FLAG_ASSET_FILENAMES
            if asset_name.startswith(f"{code} - ")
            or asset_name.startswith(f"{code}-")
        )
        if len(matches) == 1:
            filename = matches[0]
        else:
            print(f"Flag asset not found for {country_name} ({code})")
            return ""

    return f"/assets/flags/{filename}"


def create_tables():
    print("Creating database tables...")
    Base.metadata.create_all(bind=engine)
    print("Tables created successfully")


def _country_region(country_name: str) -> str:
    return next(
        (region for region, country_names in REGIONS.items() if country_name in country_names),
        "Unknown",
    )


def _metric_source(metric_type: str) -> str:
    if metric_type == "climate":
        return CLIMATE_SCORE_SOURCE
    if metric_type == "quality_of_life":
        return QUALITY_OF_LIFE_SOURCE
    if metric_type == "hdi":
        return HDI_SOURCE
    if metric_type in ("internet_speed", "visa_score", "climate_avg_temp"):
        return "other"
    return FINANCIAL_METRICS_SOURCE


def import_metrics_for_year(
    db: Session,
    year: int,
    data_frame: pd.DataFrame,
    capitals: dict,
    populations: dict,
    languages: dict,
    hdi_values: dict,
) -> tuple[int, int, int]:
    """Add or refresh one metric-year without modifying rows from other years."""
    countries_by_name = {
        country.name: country for country in db.query(Country).all()
    }
    metrics_by_key = {
        (metric.country_id, metric.metric_type): metric
        for metric in db.query(Metric).filter(Metric.year == year).all()
    }
    new_country_count = 0
    changed_metric_count = 0

    metric_mapping = {
        **METRICS_MAPPING,
        "quality_of_life": None,
        "hdi": None,
    }

    for _, row in data_frame.iterrows():
        country_name = str(row["Country"]).strip()
        code = COUNTRY_CODES.get(country_name)
        if not code:
            raise ValueError(f"No ISO2 country code configured for {country_name!r}")

        country = countries_by_name.get(country_name)
        coordinates = CAPITAL_COORDINATES.get(country_name)
        if country is None:
            reference = get_country_reference(
                country_name,
                code,
                populations,
                languages,
            )
            country = Country(
                name=country_name,
                code=code,
                capital=capitals.get(country_name, "Unknown"),
                region=_country_region(country_name),
                flag_url=get_flag_url(code, country_name),
                latitude=coordinates[0] if coordinates else 0.0,
                longitude=coordinates[1] if coordinates else 0.0,
                population=reference["population"],
                languages=reference["languages"],
                timezone=reference["timezone"],
            )
            db.add(country)
            db.flush()
            countries_by_name[country_name] = country
            new_country_count += 1
        elif coordinates and (
            country.latitude != coordinates[0] or country.longitude != coordinates[1]
        ):
            country.latitude, country.longitude = coordinates

        metric_values = {}
        for metric_type, csv_column in metric_mapping.items():
            if metric_type == "quality_of_life":
                value = calculate_quality_of_life(row)
            elif metric_type == "hdi":
                value = get_hdi_value(country_name, hdi_values)
            elif csv_column is not None:
                value = row.get(csv_column)
            else:
                continue

            if value is not None and pd.notna(value):
                metric_values[metric_type] = float(value)

        for metric_type, value in metric_values.items():
            key = (country.id, metric_type)
            metric = metrics_by_key.get(key)
            source = _metric_source(metric_type)
            if metric is None:
                metric = Metric(
                    country_id=country.id,
                    year=year,
                    metric_type=metric_type,
                    value=value,
                    source=source,
                )
                db.add(metric)
                metrics_by_key[key] = metric
                changed_metric_count += 1
            elif metric.value != value or metric.source != source:
                metric.value = value
                metric.source = source
                changed_metric_count += 1

    return len(countries_by_name), new_country_count, changed_metric_count


def load_countries_data(year: int = ACTIVE_METRICS_YEAR):
    """Import the selected merged metric year additively and idempotently."""
    print(f"\nLoading country metrics for {year}...")
    data_dir = Path(__file__).resolve().parent / "data"
    data_path = data_dir / f"merged_all_features_{year}.csv"
    data_frame = pd.read_csv(data_path)

    required_columns = set(METRICS_MAPPING.values()) | {"Country"}
    missing_columns = required_columns - set(data_frame.columns)
    if missing_columns:
        raise ValueError(
            f"Merged {year} source is missing columns: {sorted(missing_columns)}"
        )

    capitals_frame = pd.read_csv(data_dir / "capitals.csv")
    capitals = dict(zip(capitals_frame["Country"], capitals_frame["Capital"]))
    populations, languages = load_reference_data(data_dir)
    hdi_values = load_hdi_data(data_dir / "hdi.csv")

    db = SessionLocal()
    try:
        country_count, new_country_count, changed_metric_count = import_metrics_for_year(
            db,
            year,
            data_frame,
            capitals,
            populations,
            languages,
            hdi_values,
        )
        db.commit()
        print(
            f"Imported {year} metrics for {country_count} countries; "
            f"added {new_country_count} countries and inserted/updated "
            f"{changed_metric_count} metric rows."
        )
    except Exception as error:
        db.rollback()
        print(f"Error importing {year} metrics: {error}")
        raise
    finally:
        db.close()


def main():
    """Main function to populate database."""
    print("=" * 50)
    print("Azimuth Database Population Script")
    print("=" * 50)
    
    # Create tables
    create_tables()
    
    # Load countries data
    load_countries_data()
    
    print("\n" + "=" * 50)
    print("Database population completed!")
    print("=" * 50)


if __name__ == "__main__":
    main()
