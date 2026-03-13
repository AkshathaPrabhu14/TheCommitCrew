import React from "react";

type TransparencySummary = {
  total_funds_released: number;
  total_funds_to_beneficiaries: number;
  verification: {
    blockchain_verified_share: number;
    on_chain_transactions: number;
    off_chain_transactions: number;
  };
};

type DistrictRisk = {
  district: string;
  predicted_risk: number;
  true_risk?: number | null;
};

type TrustScheme = {
  scheme_id: string;
  trust_score: number;
  fraud_rate: number;
  approval_transparency: number;
  avg_processing_time_hours: number;
  district_performance: number;
};

type AlertItem = {
  ts: string;
  severity: string;
  type: string;
  message: string;
  state?: string | null;
  district?: string | null;
  scheme_id?: string | null;
};

export const TransparencyDashboard: React.FC = () => {
  return (
    <section>
      <h1>Public Transparency Dashboard</h1>
      <p>This page has moved to the new Material UI version.</p>
      <p>Use the sidebar link “Public Transparency”.</p>
    </section>
  );
};

