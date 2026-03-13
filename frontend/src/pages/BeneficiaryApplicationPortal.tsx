import React, { useEffect, useMemo, useState } from "react";
import {
  Button,
  Grid,
  MenuItem,
  Paper,
  Stack,
  TextField,
  Typography,
} from "@mui/material";
import { api } from "../lib/api";

type FormState = {
  name: string;
  aadhaar: string;
  state: string;
  district: string;
  income: string;
  familySize: string;
  occupation: string;
};

export const BeneficiaryApplicationPortal: React.FC = () => {
  const [states, setStates] = useState<string[]>([]);
  const [districts, setDistricts] = useState<string[]>([]);
  const [schemes, setSchemes] = useState<
    { score: number; scheme_name: string; schemeCategory?: string; level?: string; eligibility?: string; benefits?: string }[]
  >([]);
  const [form, setForm] = useState<FormState>({
    name: "",
    aadhaar: "",
    state: "",
    district: "",
    income: "",
    familySize: "1",
    occupation: "",
  });
  const [result, setResult] = useState<
    | null
    | {
        eligibility_status: string;
        fraud_risk: number;
        risk_band: string;
        application_id: string;
        district_risk: number | null;
        disbursement_strategy: "full_payment" | "phased" | "enhanced_verification";
      }
  >(null);
  const selectedState = useMemo(() => form.state, [form.state]);

  useEffect(() => {
    api
      .geoStates()
      .then((d) => {
        setStates(d.states ?? []);
        if (!form.state && d.states?.length) {
          setForm((f) => ({ ...f, state: d.states[0], district: "" }));
        }
      })
      .catch(() => setStates([]));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (!selectedState) return;
    api
      .geoDistricts(selectedState)
      .then((d) => {
        const list = d.districts ?? [];
        setDistricts(list);
        if (list.length && !list.includes(form.district)) {
          setForm((f) => ({ ...f, district: list[0] }));
        }
      })
      .catch(() => setDistricts([]));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [selectedState]);

  const onChange = (key: keyof FormState) => (e: React.ChangeEvent<HTMLInputElement>) => {
    setForm((f) => ({ ...f, [key]: e.target.value }));
  };

  const submit = async () => {
    setResult(null);
    const payload = {
      applicant_id: form.aadhaar, // map Aadhaar to applicant_id for demo
      scheme_id: schemes[0]?.scheme_name || "PM Housing Scheme",
      state: form.state,
      district: form.district,
      monthly_income_total: Number(form.income || 0),
      household_size: Number(form.familySize || 1),
      agent_id: null,
      past_fraud_rate: 0,
      agent_risk_score: 0,
      bank_account_hash: `BANK-${form.aadhaar || "X"}`,
      name: form.name,
      occupation: form.occupation,
    };
    const res = await api.submitApplication(payload);
    setResult(res);
  };

  const occupations: string[] = [
    "Agricultural labourer",
    "Small / marginal farmer",
    "Self-employed (shop / small business)",
    "Construction worker",
    "Factory worker",
    "Domestic worker",
    "Government employee",
    "Private sector employee",
    "Student",
    "Unemployed",
    "Retired / pensioner",
    "Self-help group member",
    "Artisan / handicrafts",
    "Fisherman",
    "Driver / transport worker",
    "Teacher",
    "Health worker (ASHA / ANM)",
  ];

  const refreshSchemes = async () => {
    const parts: string[] = [];
    if (form.state) parts.push(`State: ${form.state}`);
    if (form.district) parts.push(`District: ${form.district}`);
    if (form.income) parts.push(`Monthly income: ₹${form.income}`);
    if (form.familySize) parts.push(`Family size: ${form.familySize}`);
    if (form.occupation) parts.push(`Occupation: ${form.occupation}`);
    const query = parts.join(", ");
    if (!query) {
      setSchemes([]);
      return;
    }
    try {
      const res = await api.recommendSchemes(query, 5);
      setSchemes(res.schemes ?? []);
    } catch {
      setSchemes([]);
    }
  };

  return (
    <Stack spacing={2}>
      <Typography variant="h4" sx={{ fontWeight: 800 }}>
        Beneficiary Application Portal
      </Typography>
      <Typography variant="body2" sx={{ color: "rgba(203, 213, 245, 0.85)" }}>
        Apply for welfare schemes. The system checks eligibility and assigns an AI fraud probability score.
      </Typography>

      <Paper sx={{ p: 2.5 }}>
        <Grid container spacing={2}>
          <Grid item xs={12} md={6}>
            <TextField fullWidth label="Name" value={form.name} onChange={onChange("name")} />
          </Grid>
          <Grid item xs={12} md={6}>
            <TextField
              fullWidth
              label="Aadhaar ID"
              value={form.aadhaar}
              onChange={onChange("aadhaar")}
              inputProps={{ inputMode: "numeric" }}
            />
          </Grid>
          <Grid item xs={12} md={6}>
            <TextField
              fullWidth
              select
              label="State"
              value={form.state}
              onChange={(e) => setForm((f) => ({ ...f, state: e.target.value, district: "" }))}
            >
              {states.map((s) => (
                <MenuItem key={s} value={s}>
                  {s}
                </MenuItem>
              ))}
            </TextField>
          </Grid>
          <Grid item xs={12} md={6}>
            <TextField fullWidth select label="District" value={form.district} onChange={onChange("district")}>
              {districts.map((d) => (
                <MenuItem key={d} value={d}>
                  {d}
                </MenuItem>
              ))}
            </TextField>
          </Grid>
          <Grid item xs={12} md={4}>
            <TextField
              fullWidth
              label="Income (monthly)"
              value={form.income}
              onChange={onChange("income")}
              type="number"
            />
          </Grid>
          <Grid item xs={12} md={4}>
            <TextField
              fullWidth
              label="Family Size"
              value={form.familySize}
              onChange={onChange("familySize")}
              type="number"
            />
          </Grid>
          <Grid item xs={12} md={4}>
            <TextField
              fullWidth
              select
              label="Occupation"
              value={form.occupation}
              onChange={(e) => setForm((f) => ({ ...f, occupation: e.target.value }))}
            >
              {occupations.map((o) => (
                <MenuItem key={o} value={o}>
                  {o}
                </MenuItem>
              ))}
            </TextField>
          </Grid>
          <Grid item xs={12}>
            <Stack direction="row" spacing={2}>
              <Button variant="outlined" onClick={refreshSchemes} sx={{ borderRadius: 999, px: 3 }}>
                Suggest Eligible Schemes
              </Button>
              <Button variant="contained" onClick={submit} sx={{ borderRadius: 999, px: 3 }}>
                Submit Application
              </Button>
            </Stack>
          </Grid>
        </Grid>
      </Paper>

      {result ? (
        <Paper sx={{ p: 2.5 }}>
          <Typography variant="h6" sx={{ fontWeight: 800 }}>
            Screening Result
          </Typography>
          <Typography variant="body2">Application ID: {result.application_id}</Typography>
          <Typography variant="body2">Eligibility: {result.eligibility_status}</Typography>
          <Typography variant="body2">
            Fraud probability: {(result.fraud_risk * 100).toFixed(1)}% ({result.risk_band})
          </Typography>
          {typeof result.district_risk === "number" && (
            <Typography variant="body2">
              District leakage risk: {(result.district_risk * 100).toFixed(1)}%
            </Typography>
          )}
          <Typography variant="body2" sx={{ mt: 1, fontWeight: 600 }}>
            Recommended disbursement:{" "}
            {result.disbursement_strategy === "full_payment"
              ? "Full payment (low combined risk)"
              : result.disbursement_strategy === "phased"
              ? "Phased release (moderate risk; release in tranches)"
              : "Enhanced verification (high risk; manual checks + KYC before funds are released)"}
          </Typography>
        </Paper>
      ) : null}
      {schemes.length > 0 && (
        <Paper sx={{ p: 2.5 }}>
          <Typography variant="h6" sx={{ fontWeight: 800, mb: 1 }}>
            Suggested schemes based on your profile
          </Typography>
          <Stack spacing={1.5}>
            {schemes.map((s) => (
              <Paper key={s.scheme_name} variant="outlined" sx={{ p: 1.5 }}>
                <Typography variant="subtitle1" sx={{ fontWeight: 700 }}>
                  {s.scheme_name}
                </Typography>
                <Typography variant="caption" sx={{ color: "text.secondary" }}>
                  Match score: {(s.score * 100).toFixed(1)}%
                  {s.schemeCategory ? ` · ${s.schemeCategory}` : ""} {s.level ? ` · ${s.level}` : ""}
                </Typography>
                {s.eligibility && (
                  <Typography variant="body2" sx={{ mt: 0.5 }}>
                    <strong>Eligibility:</strong>{" "}
                    {s.eligibility.length > 260 ? `${s.eligibility.slice(0, 260)}...` : s.eligibility}
                  </Typography>
                )}
                {s.benefits && (
                  <Typography variant="body2" sx={{ mt: 0.5 }}>
                    <strong>Benefits:</strong>{" "}
                    {s.benefits.length > 260 ? `${s.benefits.slice(0, 260)}...` : s.benefits}
                  </Typography>
                )}
              </Paper>
            ))}
          </Stack>
        </Paper>
      )}
    </Stack>
  );
};

