import React, { useEffect, useState } from "react";

type SimulationResult = {
  scheme_id: string;
  months: number;
  initial_budget: number;
  effective_leakage_rate: number;
  total_leakage: number;
  total_to_beneficiaries: number;
};

type AlertItem = {
  ts: string;
  severity: string;
  type: string;
  message: string;
  state?: string | null;
  district?: string | null;
};

export const AdminPanel: React.FC = () => {
  const [simulation, setSimulation] = useState<SimulationResult | null>(null);
  const [alerts, setAlerts] = useState<AlertItem[]>([]);

  useEffect(() => {
    const run = async () => {
      const res = await fetch("http://localhost:8000/api/v1/simulation/run", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          scheme_id: "PM Housing Scheme",
          months: 12,
          initial_budget: 10000000,
          leakage_control_strength: 0.5
        }),
      });
      if (!res.ok) return;
      const data = await res.json();
      setSimulation(data);
    };
    const loadAlerts = async () => {
      const res = await fetch("http://localhost:8000/api/v1/alerts/recent?limit=10");
      if (!res.ok) return;
      const data = await res.json();
      setAlerts(data.alerts ?? []);
    };
    run();
    loadAlerts();
  }, []);

  return (
    <section>
      <h1>Admin Analytics</h1>
      <p>Monitor simulations, smart alerts, and scheme health for decision making.</p>
      {simulation && (
        <div className="kpi-row">
          <div className="kpi">
            <h2>Initial budget</h2>
            <p>₹{simulation.initial_budget.toLocaleString()}</p>
          </div>
          <div className="kpi">
            <h2>Leakage rate</h2>
            <p>{(simulation.effective_leakage_rate * 100).toFixed(1)}%</p>
          </div>
          <div className="kpi">
            <h2>Leakage amount</h2>
            <p>₹{simulation.total_leakage.toLocaleString()}</p>
          </div>
          <div className="kpi">
            <h2>Funds to beneficiaries</h2>
            <p>₹{simulation.total_to_beneficiaries.toLocaleString()}</p>
          </div>
        </div>
      )}

      {simulation && (
        <div className="card">
          <h2>Digital Twin Scenario</h2>
          <p>Scheme: {simulation.scheme_id}</p>
          <p>Months simulated: {simulation.months}</p>
          <p>Adjust leakage controls in backend to explore scenarios.</p>
        </div>
      )}

      <div className="card">
        <h2>Smart Alerts (for officials)</h2>
        {alerts.length === 0 ? (
          <p>No alerts yet. Submit multiple risky applications to trigger rules.</p>
        ) : (
          <table className="table">
            <thead>
              <tr>
                <th>Severity</th>
                <th>Type</th>
                <th>Message</th>
                <th>When</th>
              </tr>
            </thead>
            <tbody>
              {alerts.map((a, idx) => (
                <tr key={`${a.ts}-${idx}`}>
                  <td>{a.severity}</td>
                  <td>{a.type}</td>
                  <td>{a.message}</td>
                  <td>{new Date(a.ts).toLocaleString()}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </section>
  );
};

