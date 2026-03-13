import React, { useEffect, useMemo, useState } from "react";

type FormState = {
  applicantId: string;
  schemeId: string;
  state: string;
  district: string;
  income: string;
  householdSize: string;
  pastFraudRate: string;
  agentRiskScore: string;
};

export const BeneficiaryPortal: React.FC = () => {
  const [form, setForm] = useState<FormState>({
    applicantId: "",
    schemeId: "",
    state: "",
    district: "",
    income: "",
    householdSize: "",
    pastFraudRate: "0",
    agentRiskScore: "0",
  });
  const [result, setResult] = useState<
    | null
    | {
        eligibility_status: string;
        fraud_risk: number;
        risk_band: string;
        district_risk?: number | null;
        disbursement_strategy?: "full_payment" | "phased" | "enhanced_verification";
      }
  >(null);
  const [states, setStates] = useState<string[]>([]);
  const [districts, setDistricts] = useState<string[]>([]);

  const handleChange = (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
    const { name, value } = e.target;
    setForm((f) => ({ ...f, [name]: value }));
  };

  const selectedState = useMemo(() => form.state, [form.state]);

  useEffect(() => {
    const loadStates = async () => {
      const res = await fetch("http://localhost:8000/api/v1/geo/states");
      if (!res.ok) return;
      const data = await res.json();
      setStates(data.states ?? []);
      if (!form.state && data.states?.length) {
        setForm((f) => ({ ...f, state: data.states[0], district: "" }));
      }
    };
    loadStates();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (!selectedState) return;
    const loadDistricts = async () => {
      const res = await fetch(`http://localhost:8000/api/v1/geo/districts?state=${encodeURIComponent(selectedState)}`);
      if (!res.ok) return;
      const data = await res.json();
      const d = data.districts ?? [];
      setDistricts(d);
      if (d.length && !d.includes(form.district)) {
        setForm((f) => ({ ...f, district: d[0] }));
      }
    };
    loadDistricts();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [selectedState]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setResult(null);
    const payload = {
      applicant_id: form.applicantId,
      scheme_id: form.schemeId || "SCHEME-1",
      state: form.state,
      district: form.district,
      monthly_income_total: Number(form.income || 0),
      household_size: Number(form.householdSize || 1),
      agent_id: null,
      past_fraud_rate: Number(form.pastFraudRate || 0),
      agent_risk_score: Number(form.agentRiskScore || 0),
      bank_account_hash: `BANK-${form.applicantId || "X"}`,
    };
    const res = await fetch("http://localhost:8000/api/v1/applications/", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    if (!res.ok) return;
    const data = await res.json();
    setResult(data);
  };

  return (
    <section>
      <h1>Beneficiary Application Portal</h1>
      <p>Submit a sample application and see eligibility + fraud risk.</p>
      <form onSubmit={handleSubmit} className="card">
        <div className="field">
          <label>Applicant ID</label>
          <input name="applicantId" value={form.applicantId} onChange={handleChange} required />
        </div>
        <div className="field">
          <label>Scheme ID</label>
          <input name="schemeId" value={form.schemeId} onChange={handleChange} />
        </div>
        <div className="field">
          <label>State</label>
          <select name="state" value={form.state} onChange={handleChange}>
            {states.length === 0 ? <option value="">Loading...</option> : null}
            {states.map((s) => (
              <option key={s} value={s}>
                {s}
              </option>
            ))}
          </select>
        </div>
        <div className="field">
          <label>District</label>
          <select name="district" value={form.district} onChange={handleChange}>
            {districts.length === 0 ? <option value="">Select state first</option> : null}
            {districts.map((d) => (
              <option key={d} value={d}>
                {d}
              </option>
            ))}
          </select>
        </div>
        <div className="field">
          <label>Monthly Household Income (₹)</label>
          <input name="income" type="number" value={form.income} onChange={handleChange} />
        </div>
        <div className="field">
          <label>Household Size</label>
          <input name="householdSize" type="number" value={form.householdSize} onChange={handleChange} />
        </div>
        <div className="field">
          <label>Past fraud history rate (0 to 1)</label>
          <input
            name="pastFraudRate"
            type="number"
            min="0"
            max="1"
            step="0.01"
            value={form.pastFraudRate}
            onChange={handleChange}
          />
        </div>
        <div className="field">
          <label>Agent risk score (0 to 1)</label>
          <input
            name="agentRiskScore"
            type="number"
            min="0"
            max="1"
            step="0.01"
            value={form.agentRiskScore}
            onChange={handleChange}
          />
        </div>
        <button type="submit">Submit &amp; Screen</button>
      </form>
      {result && (
        <div className="card">
          <h2>Screening Result</h2>
          <p>Eligibility: {result.eligibility_status}</p>
          <p>Fraud probability: {(result.fraud_risk * 100).toFixed(1)}%</p>
          <p>Risk band: {result.risk_band}</p>
          {typeof result.district_risk === "number" && (
            <p>District leakage risk: {(result.district_risk * 100).toFixed(1)}%</p>
          )}
          {result.disbursement_strategy && (
            <p>
              Recommended disbursement:{" "}
              {result.disbursement_strategy === "full_payment"
                ? "Full payment (low combined risk)"
                : result.disbursement_strategy === "phased"
                ? "Phased release (moderate risk; staggered tranches)"
                : "Enhanced verification (high risk; manual checks and KYC first)"}
            </p>
          )}
        </div>
      )}
    </section>
  );
};

