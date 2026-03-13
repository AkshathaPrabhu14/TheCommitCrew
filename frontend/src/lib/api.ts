export const API_BASE = "http://localhost:8000/api/v1";

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`${API_BASE}${path}`, {
    ...init,
    headers: {
      "Content-Type": "application/json",
      ...(init?.headers ?? {}),
    },
  });
  if (!res.ok) {
    const text = await res.text().catch(() => "");
    throw new Error(`API ${path} failed: ${res.status} ${text}`);
  }
  return (await res.json()) as T;
}

export const api = {
  geoStates: () => request<{ states: string[] }>("/geo/states"),
  geoDistricts: (state: string) => request<{ state: string; districts: string[] }>(`/geo/districts?state=${encodeURIComponent(state)}`),

  submitApplication: (payload: unknown) =>
    request<{
      application_id: string;
      eligibility_status: string;
      fraud_risk: number;
      risk_band: string;
      district_risk: number | null;
      disbursement_strategy: "full_payment" | "phased" | "enhanced_verification";
    }>("/applications/", {
      method: "POST",
      body: JSON.stringify(payload),
    }),

  transparencySummary: () =>
    request<{
      total_funds_released: number;
      total_funds_to_beneficiaries: number;
      verification: { blockchain_verified_share: number; on_chain_transactions: number; off_chain_transactions: number };
      risk?: { high_risk_districts: number; medium_risk_districts: number; low_risk_districts: number };
    }>("/transparency/summary"),

  leakageDistricts: () => request<{ count: number; districts: { district: string; predicted_risk: number }[] }>("/leakage/districts"),

  alertsRecent: () => request<{ count: number; alerts: any[] }>("/alerts/recent?limit=10"),
  trustSchemes: () => request<{ count: number; schemes: any[] }>("/trust/schemes"),
  recommendSchemes: (query: string, topK = 5) =>
    request<{ count: number; schemes: { score: number; scheme_name: string; schemeCategory?: string; level?: string; eligibility?: string; benefits?: string; tags?: string }[] }>(
      `/schemes/recommend?query=${encodeURIComponent(query)}&top_k=${topK}`,
    ),
};

