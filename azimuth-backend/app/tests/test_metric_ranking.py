import unittest
from pathlib import Path

from app.services.metric_ranking import (
    add_country_rank_metadata,
    hdi_category,
    load_global_metric_ranks,
    rank_metric_records,
)


class TestMetricRanking(unittest.TestCase):
    def test_latest_values_rank_all_countries_and_share_places_on_ties(self):
        # Country 4 represents a country outside the current mobile page.
        records = [
            (1, "purchasing_power", 10.0, 2024),
            (1, "purchasing_power", 60.0, 2025),
            (2, "purchasing_power", 90.0, 2024),
            (3, "purchasing_power", 60.0, 2025),
            (4, "purchasing_power", 50.0, 2025),
            (1, "hdi", 0.9, 2023),
            (2, "hdi", 0.8, 2023),
            (3, "hdi", 0.8, 2023),
            (4, "hdi", 0.4, 2023),
        ]

        ranks = rank_metric_records(records)

        self.assertEqual(ranks["purchasing_power"][2], (1, 4))
        self.assertEqual(ranks["purchasing_power"][1], (2, 4))
        self.assertEqual(ranks["purchasing_power"][3], (2, 4))
        self.assertEqual(ranks["purchasing_power"][4], (4, 4))
        self.assertEqual(ranks["hdi"][1], (1, 4))
        self.assertEqual(ranks["hdi"][2], (2, 4))
        self.assertEqual(ranks["hdi"][3], (2, 4))
        self.assertEqual(ranks["hdi"][4], (4, 4))

    def test_hdi_categories_use_undp_thresholds(self):
        self.assertEqual(hdi_category(0.800), "Very high")
        self.assertEqual(hdi_category(0.700), "High")
        self.assertEqual(hdi_category(0.550), "Medium")
        self.assertEqual(hdi_category(0.549), "Low")
        self.assertIsNone(hdi_category(None))

    def test_global_places_use_full_purchasing_power_and_hdi_sources(self):
        data_dir = Path(__file__).resolve().parents[2] / "data"
        database_countries = [
            (1, "Qatar"),
            (2, "Oman"),
            (3, "United Kingdom"),
            (4, "Czech Republic"),
            (5, "Hong Kong (China)"),
            (6, "Taiwan"),
        ]

        ranks = load_global_metric_ranks(
            data_dir,
            database_countries,
            year=2025,
        )

        self.assertEqual(ranks["purchasing_power"][1][1], 139)
        self.assertEqual(ranks["purchasing_power"][1][0], 1)
        self.assertEqual(ranks["purchasing_power"][2][1], 139)
        self.assertEqual(ranks["hdi"][3][1], 193)
        self.assertIn(4, ranks["hdi"])
        self.assertIn(5, ranks["hdi"])
        self.assertNotIn(6, ranks["hdi"])

    def test_country_metadata_exposes_rank_denominator_and_category(self):
        ranks = rank_metric_records([
            (10, "purchasing_power", 70.0, 2025),
            (11, "purchasing_power", 90.0, 2025),
            (10, "hdi", 0.91, 2023),
            (11, "hdi", 0.75, 2023),
        ])
        metrics = {"purchasing_power": 70.0, "hdi": 0.91}

        add_country_rank_metadata(metrics, 10, ranks)

        self.assertEqual(metrics["purchasing_power_rank"], 2)
        self.assertEqual(metrics["purchasing_power_rank_total"], 2)
        self.assertEqual(metrics["hdi_rank"], 1)
        self.assertEqual(metrics["hdi_rank_total"], 2)
        self.assertEqual(metrics["hdi_category"], "Very high")


if __name__ == "__main__":
    unittest.main()
