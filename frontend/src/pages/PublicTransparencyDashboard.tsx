import React, { useEffect, useMemo, useState } from "react";
import { Grid, Paper, Stack, Typography } from "@mui/material";
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip, PieChart, Pie, Cell } from "recharts";
import { api } from "../lib/api";
import { KpiCard } from "../components/KpiCard";

type DistrictRisk = { district: string; predicted_risk: number };

export const PublicTransparencyDashboard: React.FC = () => {
  const [summary, setSummary] = useState<any>(null);
  const [districts, setDistricts] = useState<DistrictRisk[]>([]);

  useEffect(() => {
    api.transparencySummary().then(setSummary).catch(() => setSummary(null));
    api.leakageDistricts().then((d) => setDistricts(d.districts ?? [])).catch(() => setDistricts([]));
  }, []);

  const districtFundBars = useMemo(() => {
    // demo: fund distribution proportional to inverse risk (for visualization)
    return districts.map((d) => ({
      district: d.district,
      funds: Math.max(10, Math.round((1 - d.predicted_risk) * 100)),
    }));
  }, [districts]);

  const fraudStats = useMemo(() => {
    const low = summary?.risk?.low_risk_districts ?? 0;
    const med = summary?.risk?.medium_risk_districts ?? 0;
    const high = summary?.risk?.high_risk_districts ?? 0;
    return [
      { name: "Low", value: low, color: "#22c55e" },
      { name: "Medium", value: med, color: "#f59e0b" },
      { name: "High", value: high, color: "#ef4444" },
    ];
  }, [summary]);

  return (
    <Stack spacing={2}>
      <Typography variant="h4" sx={{ fontWeight: 800 }}>
        Public Transparency Dashboard
      </Typography>
      <Typography variant="body2" sx={{ color: "rgba(203, 213, 245, 0.85)" }}>
        Citizens can track welfare spending, district risk levels, and verification coverage.
      </Typography>

      <Grid container spacing={2}>
        <Grid item xs={12} md={4}>
          <KpiCard
            title="Total funds distributed"
            value={`₹${Number(summary?.total_funds_to_beneficiaries ?? 0).toLocaleString()}`}
          />
        </Grid>
        <Grid item xs={12} md={4}>
          <KpiCard
            title="Total funds released"
            value={`₹${Number(summary?.total_funds_released ?? 0).toLocaleString()}`}
          />
        </Grid>
        <Grid item xs={12} md={4}>
          <KpiCard
            title="Blockchain verified share"
            value={`${Math.round((summary?.verification?.blockchain_verified_share ?? 0) * 100)}%`}
            subtitle={`On-chain tx: ${Number(summary?.verification?.on_chain_transactions ?? 0).toLocaleString()}`}
          />
        </Grid>
      </Grid>

      <Grid container spacing={2}>
        <Grid item xs={12} lg={8}>
          <Paper sx={{ p: 2.5 }}>
            <Typography variant="h6" sx={{ fontWeight: 800, mb: 1 }}>
              District-wise fund distribution (demo)
            </Typography>
            <div style={{ height: 340 }}>
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={districtFundBars}>
                  <XAxis dataKey="district" tick={{ fill: "#cbd5f5" }} />
                  <YAxis tick={{ fill: "#cbd5f5" }} />
                  <Tooltip />
                  <Bar dataKey="funds" fill="#1d4ed8" radius={[8, 8, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </Paper>
        </Grid>
        <Grid item xs={12} lg={4}>
          <Paper sx={{ p: 2.5, height: "100%" }}>
            <Typography variant="h6" sx={{ fontWeight: 800, mb: 1 }}>
              Fraud / risk statistics
            </Typography>
            <Typography variant="caption" sx={{ color: "rgba(203, 213, 245, 0.75)" }}>
              District risk buckets from leakage ML (low/medium/high).
            </Typography>
            <div style={{ height: 320, marginTop: 8 }}>
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie data={fraudStats} dataKey="value" nameKey="name" outerRadius={110}>
                    {fraudStats.map((e) => (
                      <Cell key={e.name} fill={e.color} />
                    ))}
                  </Pie>
                  <Tooltip />
                </PieChart>
              </ResponsiveContainer>
            </div>
          </Paper>
        </Grid>
      </Grid>
    </Stack>
  );
};

