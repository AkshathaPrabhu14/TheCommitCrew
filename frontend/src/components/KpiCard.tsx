import React from "react";
import { Paper, Stack, Typography } from "@mui/material";

export const KpiCard: React.FC<{
  title: string;
  value: string;
  subtitle?: string;
}> = ({ title, value, subtitle }) => {
  return (
    <Paper sx={{ p: 2, height: "100%" }}>
      <Stack spacing={0.5}>
        <Typography variant="body2" sx={{ color: "rgba(203, 213, 245, 0.9)" }}>
          {title}
        </Typography>
        <Typography
          variant="h5"
          sx={{
            fontWeight: 700,
            wordBreak: "break-word",
            overflow: "hidden",
            textOverflow: "ellipsis",
            display: "block",
          }}
        >
          {value}
        </Typography>
        {subtitle ? (
          <Typography variant="caption" sx={{ color: "rgba(203, 213, 245, 0.75)" }}>
            {subtitle}
          </Typography>
        ) : null}
      </Stack>
    </Paper>
  );
};

