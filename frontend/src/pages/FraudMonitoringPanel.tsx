import React, { useMemo, useState } from "react";
import {
  Chip,
  Grid,
  MenuItem,
  Paper,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  TextField,
  Typography,
} from "@mui/material";

// Demo data until backend exposes a full applications list
const DEMO_ROWS = [
  { application_id: "APP-123", district: "Bengaluru", fraud_risk: 0.12 },
  { application_id: "APP-456", district: "Raichur", fraud_risk: 0.81 },
  { application_id: "APP-789", district: "Kalaburagi", fraud_risk: 0.72 },
];

export const FraudMonitoringPanel: React.FC = () => {
  const [district, setDistrict] = useState<string>("All");
  const [riskLevel, setRiskLevel] = useState<string>("All");

  const rows = useMemo(() => {
    return DEMO_ROWS.filter((r) => (district === "All" ? true : r.district === district)).filter((r) => {
      if (riskLevel === "All") return true;
      if (riskLevel === "High") return r.fraud_risk >= 0.7;
      if (riskLevel === "Medium") return r.fraud_risk >= 0.3 && r.fraud_risk < 0.7;
      return r.fraud_risk < 0.3;
    });
  }, [district, riskLevel]);

  const allDistricts = ["All", ...Array.from(new Set(DEMO_ROWS.map((r) => r.district)))];

  return (
    <Stack spacing={2}>
      <Typography variant="h4" sx={{ fontWeight: 800 }}>
        Fraud Monitoring Panel
      </Typography>
      <Typography variant="body2" sx={{ color: "rgba(203, 213, 245, 0.85)" }}>
        Review applications with AI fraud probability scores and prioritize manual verification.
      </Typography>

      <Paper sx={{ p: 2.5 }}>
        <Grid container spacing={2}>
          <Grid item xs={12} md={6}>
            <TextField fullWidth select label="District" value={district} onChange={(e) => setDistrict(e.target.value)}>
              {allDistricts.map((d) => (
                <MenuItem key={d} value={d}>
                  {d}
                </MenuItem>
              ))}
            </TextField>
          </Grid>
          <Grid item xs={12} md={6}>
            <TextField
              fullWidth
              select
              label="Risk level"
              value={riskLevel}
              onChange={(e) => setRiskLevel(e.target.value)}
            >
              {["All", "Low", "Medium", "High"].map((r) => (
                <MenuItem key={r} value={r}>
                  {r}
                </MenuItem>
              ))}
            </TextField>
          </Grid>
        </Grid>
      </Paper>

      <Paper sx={{ p: 2.5 }}>
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Application ID</TableCell>
              <TableCell>District</TableCell>
              <TableCell>Fraud probability</TableCell>
              <TableCell>Flag</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {rows.map((r) => {
              const isHigh = r.fraud_risk >= 0.7;
              const isMedium = r.fraud_risk >= 0.3 && r.fraud_risk < 0.7;
              return (
                <TableRow key={r.application_id} sx={isHigh ? { bgcolor: "rgba(239, 68, 68, 0.15)" } : undefined}>
                  <TableCell>{r.application_id}</TableCell>
                  <TableCell>{r.district}</TableCell>
                  <TableCell>{(r.fraud_risk * 100).toFixed(1)}%</TableCell>
                  <TableCell>
                    {isHigh ? (
                      <Chip color="error" size="small" label="High risk" />
                    ) : isMedium ? (
                      <Chip color="warning" size="small" label="Needs review" />
                    ) : (
                      <Chip color="success" size="small" label="Low risk" />
                    )}
                  </TableCell>
                </TableRow>
              );
            })}
          </TableBody>
        </Table>
      </Paper>
    </Stack>
  );
};

