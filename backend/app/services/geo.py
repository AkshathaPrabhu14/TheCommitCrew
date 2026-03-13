from __future__ import annotations

from functools import lru_cache
from pathlib import Path
import json

import pandas as pd


PROJECT_ROOT = Path(__file__).resolve().parents[3]
DISTRICT_DATA = PROJECT_ROOT / "ML Data for District Leakage Prediction - ML Data for District Leakage Prediction.csv"
STATE_DISTRICT_JSON = PROJECT_ROOT / "data" / "reference" / "states-and-districts.json"


BASE_STATES: dict[str, list[str]] = {
    # States
    "Andhra Pradesh": ["Anantapur", "Chittoor", "Guntur", "Krishna"],
    "Arunachal Pradesh": ["Itanagar"],
    "Assam": ["Kamrup Metropolitan", "Nagaon", "Dibrugarh"],
    "Bihar": ["Patna", "Gaya", "Muzaffarpur"],
    "Chhattisgarh": ["Raipur", "Bilaspur"],
    "Goa": ["North Goa", "South Goa"],
    "Gujarat": ["Ahmedabad", "Surat", "Vadodara"],
    "Haryana": ["Gurugram", "Faridabad", "Hisar"],
    "Himachal Pradesh": ["Shimla", "Kangra"],
    "Jharkhand": ["Ranchi", "Jamshedpur"],
    "Karnataka": [],  # will be populated from your leakage CSV
    "Kerala": ["Thiruvananthapuram", "Kochi", "Kozhikode"],
    "Madhya Pradesh": ["Bhopal", "Indore", "Gwalior"],
    "Maharashtra": ["Mumbai", "Pune", "Nagpur"],
    "Manipur": ["Imphal East", "Imphal West"],
    "Meghalaya": ["Shillong"],
    "Mizoram": ["Aizawl"],
    "Nagaland": ["Kohima", "Dimapur"],
    "Odisha": ["Bhubaneswar", "Cuttack"],
    "Punjab": ["Ludhiana", "Amritsar", "Jalandhar"],
    "Rajasthan": ["Jaipur", "Jodhpur", "Udaipur"],
    "Sikkim": ["Gangtok"],
    "Tamil Nadu": ["Chennai", "Coimbatore", "Madurai"],
    "Telangana": ["Hyderabad", "Warangal"],
    "Tripura": ["Agartala"],
    "Uttar Pradesh": ["Lucknow", "Kanpur", "Varanasi"],
    "Uttarakhand": ["Dehradun", "Haridwar"],
    "West Bengal": ["Kolkata", "Howrah", "Darjeeling"],
    # Union Territories
    "Andaman and Nicobar Islands": ["Port Blair"],
    "Chandigarh": ["Chandigarh"],
    "Dadra and Nagar Haveli and Daman and Diu": ["Daman", "Silvassa"],
    "Delhi": ["New Delhi", "South Delhi", "North Delhi"],
    "Jammu and Kashmir": ["Srinagar", "Jammu"],
    "Ladakh": ["Leh", "Kargil"],
    "Lakshadweep": ["Kavaratti"],
    "Puducherry": ["Puducherry", "Karaikal"],
}


@lru_cache(maxsize=1)
def get_states_and_districts() -> dict[str, list[str]]:
    """
    Geo reference used by the frontend.

    Priority:
    1) If `states-and-districts.json` exists (from Indian-States-And-Districts GitHub repo),
       load all official states -> districts from that file.
    2) Otherwise, fall back to BASE_STATES, and for Karnataka enrich from your leakage CSV.
    """
    # 1) Load from full reference JSON if present
    if STATE_DISTRICT_JSON.exists():
        with STATE_DISTRICT_JSON.open("r", encoding="utf-8") as f:
            data = json.load(f)
        # expected format: { "states": [ { "state": "...", "districts": [..] }, ... ] }
        if isinstance(data, dict) and "states" in data:
            mapping: dict[str, list[str]] = {}
            for entry in data["states"]:
                name = str(entry.get("state") or "").strip()
                dists = [str(d).strip() for d in entry.get("districts", []) if str(d).strip()]
                if name:
                    mapping[name] = dists
            if mapping:
                return mapping

    # 2) Fallback: curated base list
    data = {k: list(v) for k, v in BASE_STATES.items()}
    if DISTRICT_DATA.exists():
        df = pd.read_csv(DISTRICT_DATA)
        if "District" in df.columns:
            ka_districts = sorted(df["District"].astype(str).dropna().unique().tolist())
            if ka_districts:
                data["Karnataka"] = ka_districts
    return data


def list_states() -> list[str]:
    return sorted(get_states_and_districts().keys())


def list_districts(state: str) -> list[str]:
    data = get_states_and_districts()
    for k, v in data.items():
        if k.strip().lower() == state.strip().lower():
            return v
    return []

