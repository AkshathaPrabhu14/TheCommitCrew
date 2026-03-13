## What I trained from `updated_data.csv`

This dataset is a **welfare scheme knowledge-base** (scheme name, eligibility text, documents, category/level, etc.).  
So the most useful training for your project statement is an **application-stage AI module** that can:

- **Find relevant schemes fast** for a beneficiary profile (semantic-ish search using TF‑IDF).
- **Auto-categorize schemes** (`schemeCategory` and `level`) from their text, to keep your scheme catalog clean and consistent.

The fraud/leakage models need **transaction / beneficiary / disbursement** labeled data (not present in this CSV). If you want, we can train those next using your other datasets (e.g., `creditcard.csv` for fraud-like patterns, and district data for leakage risk).

## How to run

### 1) Train and save artifacts

```bash
python train_scheme_models.py --data updated_data.csv --out models
```

This writes:

- `models/scheme_text_schemeCategory_clf.joblib` (+ metrics JSON)
- `models/scheme_text_level_clf.joblib` (+ metrics JSON)
- `models/scheme_search_*` (vectorizer + sparse matrix + corpus)

### 2) Search schemes (used in eligibility verification flow)

```bash
python scheme_search.py --models models --query "income below 2 lakh, student scholarship, karnataka" --top-k 5
```

## GovGuard AI Welfare Governance Platform

This project is a full-stack prototype of an AI-powered governance platform that monitors and secures government welfare schemes.

It implements:
- **Beneficiary application portal** (React)
- **AI fraud detection and eligibility screening** (FastAPI + Python)
- **Digital twin simulation of fund distribution**
- **Blockchain-based fund tracking stubs**
- **Public transparency dashboard**

### 1. Backend (FastAPI)

Location: `backend/`

- App entrypoint: `backend/app/main.py`
  - `/health`
  - `/api/v1/applications/` – submit sample application, returns eligibility + fraud risk + risk band.
  - `/api/v1/fraud/score` – risk-only scoring endpoint.
  - `/api/v1/transparency/summary` – aggregate transparency data for public dashboard.
  - `/api/v1/simulation/run` – digital twin simulation of leakage vs controls.
  - `/api/v1/blockchain/stats` – blockchain fund-tracking summary (stub).
- Data pipeline: `backend/data_pipeline/` – cleaning + feature engineering for Kaggle + SECC-style data.

Run backend:

```bash
cd backend
python -m pip install -r requirements.txt
python -m pip install -e .
uvicorn app.main:app --reload --port 8000
```

### 2. Frontend (React + Vite)

Location: `frontend/`

Views:
- `BeneficiaryPortal` – submit an application and see eligibility + fraud risk.
- `AdminPanel` – view digital twin simulation output.
- `TransparencyDashboard` – public view of funds, risk, and blockchain stats.

Run frontend:

```bash
cd frontend
npm install
npm run dev
```

Then open `http://localhost:5173` in your browser.

### 3. Data & models

- Use Kaggle credit-card fraud and PaySim datasets with the preprocessing pipeline in `backend/data_pipeline/` to prototype fraud models.
- Use SECC-like household data and Indian Census district tables mapped via `data/reference/district_mapping_template.csv` for eligibility and leakage models.
- Replace the current heuristic risk scorer in `backend/app/services/risk.py` with a trained model that consumes the processed feature tables.
- Datasets Used
The project uses multiple datasets to simulate different components of the governance pipeline:
Credit Card Fraud Dataset
Used to train the fraud detection model.
https://www.kaggle.com/datasets/mlg-ulb/creditcardfraud
PaySim Financial Fraud Dataset
Used to model financial transaction behavior and anomalies.
https://www.kaggle.com/datasets/ealaxi/paysim1
SECC Household Dataset
Used for beneficiary eligibility and socioeconomic indicators.
https://secc.dord.gov.in/
Indian Census District Data
Used to compute district-level risk indicators and demographic features.
https://censusindia.gov.in/

