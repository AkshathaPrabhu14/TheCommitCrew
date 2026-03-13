## Data preprocessing pipeline (governance platform)

This repo contains a Python preprocessing pipeline that:
- cleans the credit-card fraud dataset
- normalizes income and demographic fields from the Indian household dataset
- maps district names from the government expenditure dataset to canonical districts
- creates synthetic features like `agent_risk_score` and `past_fraud_history`
- outputs training-ready tables for the platform’s ML models

### Input datasets

Place your raw files anywhere and point the CLI at them. Supported formats: **CSV** or **Parquet**.

You also need a district reference mapping CSV like `data/reference/district_mapping_template.csv`.

### Run

From the workspace root:

```bash
python -m pip install -r backend/requirements.txt

python backend/run_preprocessing.py ^
  --fraud "PATH\\TO\\fraud.csv" ^
  --household "PATH\\TO\\household.csv" ^
  --gov "PATH\\TO\\gov_expenditure.csv" ^
  --district-map "data\\reference\\district_mapping_template.csv" ^
  --project-root .
```

Outputs are written to `artifacts/processed/`.

